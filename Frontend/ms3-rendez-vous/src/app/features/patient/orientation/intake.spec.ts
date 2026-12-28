import {
  analyzeIntake,
  buildAppointmentMotif,
  extractDuration,
  hasWarningSign,
  matchDoctors,
} from './intake';

describe('Pré-orientation MediConnect', () => {
  it('organise les symptômes du scénario donné sans produire un diagnostic', () => {
    const result = analyzeIntake({
      description: 'J’ai des maux de tête et de la fièvre depuis deux jours.',
      duration: '',
      details: '',
      intensity: 'moderee',
      urgency: 'no',
    });
    expect(result.symptoms).toEqual(['Maux de tête', 'Fièvre']);
    expect(result.duration).toBe('2 jours');
    expect(result.specialty).toBe('Médecine générale');
    expect(result.urgent).toBe(false);
    expect(result.title).toContain('orientation');
  });

  it('oriente les symptômes cutanés vers la dermatologie', () => {
    const result = analyzeIntake({
      description: 'J’ai des plaques et des démangeaisons.',
      duration: '3 jours',
      details: '',
      intensity: 'legere',
      urgency: 'no',
    });
    expect(result.specialty).toBe('Dermatologie');
    expect(result.urgent).toBe(false);
  });

  it('bloque la suite si une alerte est signalée, détectée ou incertaine', () => {
    expect(
      analyzeIntake({
        description: 'J’ai mal à la poitrine.',
        duration: '',
        details: '',
        intensity: 'moderee',
        urgency: 'no',
      }).urgent,
    ).toBe(true);
    expect(
      analyzeIntake({
        description: 'Je suis fatigué.',
        duration: '',
        details: '',
        intensity: 'moderee',
        urgency: 'unsure',
      }).urgent,
    ).toBe(true);
    expect(hasWarningSign('difficulté importante à respirer')).toBe(true);
  });

  it('construit le motif transmis seulement lors de la réservation', () => {
    const result = analyzeIntake({
      description: 'Fièvre et fatigue',
      duration: '2 jours',
      details: 'Pas de traitement.',
      intensity: 'legere',
      urgency: 'no',
    });
    expect(buildAppointmentMotif(result)).toContain('depuis 2 jours');
    expect(extractDuration('J’ai de la fièvre depuis deux jours.')).toBe('2 jours');
  });

  it('classe les médecins de spécialité correspondante selon leurs vrais prochains créneaux', () => {
    const analysis = analyzeIntake({
      description: 'Maux de tête et fièvre depuis deux jours.',
      duration: '',
      details: '',
      intensity: 'moderee',
      urgency: 'no',
    });
    const doctors = [
      { id: 1, userId: 'a', nom: 'Dr Plus tard', specialite: 'Médecine générale', ville: 'Tunis' },
      {
        id: 2,
        userId: 'b',
        nom: 'Dr Disponible',
        specialite: 'Médecin généraliste',
        ville: 'Ariana',
      },
      { id: 3, userId: 'c', nom: 'Dr Dermatologie', specialite: 'Dermatologie', ville: 'Tunis' },
    ];
    const slot = {
      id: 7,
      medecinId: 2,
      debut: new Date(Date.now() + 86_400_000).toISOString(),
      fin: new Date(Date.now() + 86_400_000 + 1_800_000).toISOString(),
      disponible: true,
    };
    const matches = matchDoctors(analysis, doctors, [slot]);
    expect(matches.map((match) => match.doctor.id)).toEqual([2, 1]);
    expect(matches[0].slots[0].id).toBe(7);
  });
});
