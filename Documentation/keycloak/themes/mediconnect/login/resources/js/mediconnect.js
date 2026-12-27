// Page de connexion MediConnect : comptes de demonstration et affichage du mot de passe
document.querySelectorAll('[data-compte]').forEach(function (bouton) {
  bouton.addEventListener('click', function () {
    var compte = bouton.getAttribute('data-compte');
    document.getElementById('username').value = compte;
    document.getElementById('password').value = compte;
    document.querySelectorAll('[data-compte]').forEach(function (b) { b.classList.remove('actif'); });
    bouton.classList.add('actif');
  });
});

var oeil = document.getElementById('voir-mdp');
if (oeil) {
  oeil.addEventListener('click', function () {
    var champ = document.getElementById('password');
    champ.type = champ.type === 'password' ? 'text' : 'password';
  });
}
