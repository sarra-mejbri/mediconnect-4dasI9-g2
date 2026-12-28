import { Doctor, Slot } from '../../../core/models/mediconnect.models';

export type UrgencyAnswer = 'no' | 'yes' | 'unsure';
export type Intensity = 'legere' | 'moderee' | 'intense';

export interface IntakeAnswers {
  description: string;
  duration: string;
  intensity: Intensity;
  details: string;
  urgency: UrgencyAnswer;
}

export interface IntakeAnalysis {
  symptoms: string[];
  duration: string;
  details: string;
  specialty: string;
  priority: boolean;
  urgent: boolean;
  title: string;
  summary: string;
}

export interface DoctorMatch {
  doctor: Doctor;
  slots: Slot[];
}

const symptomTerms: Array<[string, string[]]> = [
  ['Maux de tête', ['mal de tete', 'maux de tete', 'migraine', 'cephalee']],
  ['Fièvre', ['fievre', 'temperature']],
  ['Toux', ['toux', 'tousse']],
  ['Fatigue', ['fatigue', 'epuise', 'epuisement']],
  ['Douleur', ['douleur', 'mal au', 'mal a']],
  ['Nausées', ['nausee', 'nausees', 'envie de vomir']],
  ['Troubles digestifs', ['diarrhee', 'constipation', 'vomissement', 'ventre']],
  ['Éruption ou démangeaisons', ['eruption', 'bouton', 'demangeaison', 'plaques', 'rougeur']],
  ['Gêne respiratoire', ['essouffle', 'respiration', 'respire mal']],
];

const warningTerms = [
  'douleur thoracique',
  'oppression thoracique',
  'mal a la poitrine',
  'difficulte importante a respirer',
  'difficulte a respirer',
  'respire tres mal',
  'perte de connaissance',
  'inconscient',
  'convulsion',
  'paralysie soudaine',
  'saignement abondant',
];

export function normalizeIntakeText(value: string): string {
  return value
    .toLocaleLowerCase('fr')
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .replace(/[’']/g, ' ');
}

export function hasWarningSign(value: string): boolean {
  const normalized = normalizeIntakeText(value);
  return warningTerms.some((term) => normalized.includes(term));
}

export function extractDuration(value: string): string {
  const match = normalizeIntakeText(value).match(
    /\b(?:depuis|pendant|durant)\s+(\d+|un|une|deux|trois|quatre|cinq|six|sept|huit|neuf|dix)\s*(jours?|semaines?|mois|heures?|ans?)\b/,
  );
  if (!match) return '';
  const numberWords: Record<string, string> = {
    un: '1',
    une: '1',
    deux: '2',
    trois: '3',
    quatre: '4',
    cinq: '5',
    six: '6',
    sept: '7',
    huit: '8',
    neuf: '9',
    dix: '10',
  };
  return `${numberWords[match[1]] ?? match[1]} ${match[2]}`;
}

export function analyzeIntake(answers: IntakeAnswers): IntakeAnalysis {
  const text = normalizeIntakeText(`${answers.description} ${answers.details}`);
  const symptoms = symptomTerms
    .filter(([, terms]) => terms.some((term) => text.includes(term)))
    .map(([label]) => label);
  const urgent = answers.urgency !== 'no' || hasWarningSign(text);
  const skin = ['eruption', 'bouton', 'demangeaison', 'plaques', 'rougeur'].some((term) =>
    text.includes(term),
  );
  const specialty = skin ? 'Dermatologie' : 'Médecine générale';
  const priority = answers.intensity === 'intense' || /\b(?:aggrave|empire|pire)\b/.test(text);
  return {
    symptoms: symptoms.length ? symptoms : ['Symptômes décrits librement'],
    duration:
      answers.duration.trim() ||
      extractDuration(answers.description) ||
      'À préciser avec le médecin',
    details: answers.details.trim() || 'À recueillir pendant la consultation',
    specialty: urgent ? '' : specialty,
    priority,
    urgent,
    title: urgent
      ? 'Une évaluation médicale urgente peut être nécessaire'
      : 'Une orientation initiale est prête',
    summary: answers.description.trim(),
  };
}

export function buildAppointmentMotif(analysis: IntakeAnalysis): string {
  const alreadyInDescription = Boolean(extractDuration(analysis.summary));
  const duration =
    analysis.duration && analysis.duration !== 'À préciser avec le médecin' && !alreadyInDescription
      ? ` depuis ${analysis.duration}`
      : '';
  return `Pré-consultation MediConnect — ${analysis.summary.trim()}${duration}`.slice(0, 1000);
}

export function matchDoctors(
  analysis: IntakeAnalysis,
  doctors: Doctor[],
  availableSlots: Slot[],
): DoctorMatch[] {
  if (analysis.urgent || !analysis.specialty) return [];
  const wanted = normalizeIntakeText(analysis.specialty);
  const matches = doctors.filter(
    (doctor) => doctor.actif !== false && specialtyMatches(wanted, doctor.specialite),
  );
  return matches
    .map((doctor) => ({
      doctor,
      slots: availableSlots
        .filter(
          (slot) =>
            slot.medecinId === doctor.id &&
            slot.disponible &&
            new Date(slot.debut).getTime() > Date.now(),
        )
        .sort((a, b) => a.debut.localeCompare(b.debut)),
    }))
    .sort((a, b) => {
      if (a.slots.length && !b.slots.length) return -1;
      if (b.slots.length && !a.slots.length) return 1;
      return (
        (a.slots[0]?.debut ?? '9999').localeCompare(b.slots[0]?.debut ?? '9999') ||
        a.doctor.nom.localeCompare(b.doctor.nom, 'fr')
      );
    });
}

function specialtyMatches(wanted: string, actual: string): boolean {
  const value = normalizeIntakeText(actual);
  if (value.includes(wanted)) return true;
  if (wanted === 'medecine generale')
    return value.includes('generaliste') || value.includes('medecine familiale');
  if (wanted === 'dermatologie') return value.includes('dermat') || value.includes('peau');
  return false;
}
