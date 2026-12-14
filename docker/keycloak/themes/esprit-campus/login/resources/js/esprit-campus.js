/* ESPRIT Campus : fond anime, halo de la carte, ordre des champs, force du mot de passe, Verr. Maj. */
(function () {
  'use strict';

  function ready(fn) {
    if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', fn);
    else fn();
  }

  function group(input) { return input && input.closest('.pf-v5-c-form__group'); }

  // Fond : trois halos qui derivent lentement (le mouvement est coupe en CSS si l'utilisateur prefere moins d'animation).
  function addBackground() {
    if (document.querySelector('.ec-bg')) return;
    var bg = document.createElement('div');
    bg.className = 'ec-bg';
    bg.setAttribute('aria-hidden', 'true');
    bg.innerHTML = '<i class="ec-orb ec-orb-red"></i><i class="ec-orb ec-orb-blue"></i><i class="ec-orb ec-orb-amber"></i><i class="ec-grid"></i>';
    document.body.insertBefore(bg, document.body.firstChild);
  }

  // Halo : un reflet suit la souris sur le bord de la carte.
  function addSpotlight() {
    var card = document.querySelector('.pf-v5-c-login__main');
    if (!card) return;
    card.addEventListener('pointermove', function (e) {
      var r = card.getBoundingClientRect();
      card.style.setProperty('--mx', (e.clientX - r.left) + 'px');
      card.style.setProperty('--my', (e.clientY - r.top) + 'px');
    });
  }

  // Prenom, nom, e-mail, identifiant, puis mots de passe (Keycloak met l'identifiant en premier).
  function reorderRegisterFields() {
    var form = document.getElementById('kc-register-form');
    if (!form) return;
    var submit = form.querySelector('input[type="submit"], button[type="submit"]');
    var anchor = submit && submit.closest('.pf-v5-c-form__group, #kc-form-buttons');
    ['firstName', 'lastName', 'email', 'username', 'password', 'password-confirm'].forEach(function (id) {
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
    (group(pw) || pw.parentNode).appendChild(note);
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
    addBackground();
    addSpotlight();
    reorderRegisterFields();
    addStrength();
    addCapsLockWarning();
    loadingOnSubmit();
  });
})();
