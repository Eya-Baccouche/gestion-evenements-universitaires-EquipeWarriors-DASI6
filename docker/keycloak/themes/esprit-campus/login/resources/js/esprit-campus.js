/* ESPRIT Campus : panneau d'accueil, ordre des champs, force du mot de passe, Verr. Maj. */
(function () {
  'use strict';

  function ready(fn) {
    if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', fn);
    else fn();
  }

  // Texte statique uniquement (aucune donnee utilisateur), donc innerHTML est sans risque ici.
  var ASIDE = '' +
    '<div class="ec-brand"><span class="ec-brand-mark"></span>ESPRIT Campus Events</div>' +
    '<div class="ec-lead">' +
      '<h2>Toute la vie du campus, sur un seul planning.</h2>' +
      '<p>Conférences, hackathons, forums partenaires : réserve ta place, forme ton équipe et retrouve tes points.</p>' +
    '</div>' +
    '<div class="ec-week" aria-hidden="true">' +
      '<p class="ec-week-title">Exemple de semaine sur le campus</p>' +
      '<div class="ec-days">' +
        day('Lun', chip('Conférence IA', 'Amphi A · 14 h', '', 1)) +
        day('Mar', chip('Hackathon', '48 h · équipes de 4', 'is-amber is-tall', 2), chip('Atelier', 'Salle B12', 'is-blue', 3)) +
        day('Mer', chip('Forum partenaires', 'Hall · 10 h', 'is-blue is-tall', 4)) +
        day('Jeu', chip('Match de robots', 'Gymnase · 16 h', 'is-amber', 5), chip('Atelier', 'Salle C3', '', 6)) +
        day('Ven', chip('Remise des prix', 'Amphi A · 17 h', 'is-tall', 7)) +
      '</div>' +
    '</div>' +
    '<ul class="ec-points">' +
      '<li>Réserve ta place et gagne des points de fidélité.</li>' +
      '<li>Forme une équipe pour les compétitions.</li>' +
      '<li>Donne ton avis sur les événements suivis.</li>' +
    '</ul>';

  function chip(title, meta, cls, i) {
    return '<div class="ec-chip ' + cls + '" style="--i:' + i + '"><b>' + title + '</b><span>' + meta + '</span></div>';
  }
  function day(name) {
    var rest = Array.prototype.slice.call(arguments, 1).join('');
    return '<div class="ec-day"><div class="ec-day-name">' + name + '</div>' + rest + '</div>';
  }

  function addAside() {
    var root = document.querySelector('.pf-v5-c-login');
    if (!root || document.querySelector('.ec-aside')) return;
    var aside = document.createElement('aside');
    aside.className = 'ec-aside';
    aside.innerHTML = ASIDE;
    root.insertBefore(aside, root.firstChild);
  }

  function group(input) { return input && input.closest('.pf-v5-c-form__group'); }

  // Prenom, nom, e-mail, identifiant, puis mots de passe (Keycloak met l'identifiant en premier).
  function reorderRegisterFields() {
    var form = document.getElementById('kc-register-form');
    if (!form) return;
    var submit = form.querySelector('input[type="submit"], button[type="submit"]');
    var anchor = submit && submit.closest('.pf-v5-c-form__group, #kc-form-buttons');
    var ids = ['firstName', 'lastName', 'email', 'username', 'password', 'password-confirm'];
    ids.forEach(function (id) {
      var g = group(document.getElementById(id));
      if (g && anchor && g.parentNode === anchor.parentNode) g.parentNode.insertBefore(g, anchor);
    });
  }

  var RULES = [
    ['Au moins 8 caractères', function (v) { return v.length >= 8; }],
    ['Une majuscule', function (v) { return /[A-Z]/.test(v); }],
    ['Un chiffre', function (v) { return /\d/.test(v); }],
    ['Un symbole', function (v) { return /[^A-Za-z0-9]/.test(v); }]
  ];
  var LABELS = ['Trop court', 'Faible', 'Moyen', 'Bon', 'Solide'];

  function addStrength() {
    var pw = document.getElementById('password');
    var confirm = document.getElementById('password-confirm');
    if (!pw || !confirm || !document.getElementById('kc-register-form')) return;

    var meter = document.createElement('div');
    meter.className = 'ec-meter';
    meter.setAttribute('data-score', '0');
    meter.innerHTML = '<i></i><i></i><i></i><i></i>';
    var hint = document.createElement('p');
    hint.className = 'ec-hint';
    hint.setAttribute('aria-live', 'polite');
    var rules = document.createElement('ul');
    rules.className = 'ec-rules';
    RULES.forEach(function (r) { var li = document.createElement('li'); li.textContent = r[0]; rules.appendChild(li); });

    var host = group(pw);
    host.appendChild(meter); host.appendChild(hint); host.appendChild(rules);

    function update() {
      var v = pw.value, score = 0;
      RULES.forEach(function (r, i) {
        var ok = r[1](v);
        rules.children[i].className = ok ? 'is-ok' : '';
        if (ok) score++;
      });
      if (!v) { meter.setAttribute('data-score', '0'); hint.textContent = ''; return; }
      meter.setAttribute('data-score', String(score));
      hint.textContent = 'Solidité : ' + LABELS[score];
      checkMatch();
    }

    var matchHint = document.createElement('p');
    matchHint.className = 'ec-hint';
    matchHint.setAttribute('aria-live', 'polite');
    group(confirm).appendChild(matchHint);

    function checkMatch() {
      if (!confirm.value) { matchHint.textContent = ''; matchHint.className = 'ec-hint'; return; }
      var same = confirm.value === pw.value;
      matchHint.textContent = same ? 'Les mots de passe correspondent.' : 'Les mots de passe sont différents.';
      matchHint.className = 'ec-hint ' + (same ? 'is-ok' : 'is-bad');
    }

    pw.addEventListener('input', update);
    confirm.addEventListener('input', checkMatch);
  }

  function addCapsLockWarning() {
    var pw = document.getElementById('password');
    if (!pw || document.getElementById('kc-register-form')) return;
    var note = document.createElement('p');
    note.className = 'ec-caps';
    note.textContent = 'Verr. Maj. est activé.';
    note.hidden = true;
    var host = group(pw) || pw.parentNode;
    host.appendChild(note);
    function check(e) { if (e.getModifierState) note.hidden = !e.getModifierState('CapsLock'); }
    pw.addEventListener('keydown', check);
    pw.addEventListener('keyup', check);
    pw.addEventListener('blur', function () { note.hidden = true; });
  }

  // Evite le double envoi : le bouton se grise pendant la requete.
  function loadingOnSubmit() {
    document.querySelectorAll('form').forEach(function (f) {
      f.addEventListener('submit', function () {
        var b = f.querySelector('button[type="submit"], input[type="submit"]');
        if (b) { b.classList.add('is-loading'); b.setAttribute('aria-busy', 'true'); }
      });
    });
  }

  ready(function () {
    addAside();
    reorderRegisterFields();
    addStrength();
    addCapsLockWarning();
    loadingOnSubmit();
  });
})();
