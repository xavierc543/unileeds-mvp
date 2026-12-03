// Bulma is CSS-only, so the mobile burger needs this small toggle.
document.addEventListener('DOMContentLoaded', function () {
  document.querySelectorAll('.navbar-burger').forEach(function (burger) {
    var menu = document.getElementById(burger.dataset.target);
    if (!menu) return;

    function setOpen(open) {
      burger.classList.toggle('is-active', open);
      menu.classList.toggle('is-active', open);
      burger.setAttribute('aria-expanded', String(open));
      burger.setAttribute('aria-label', open ? 'Close menu' : 'Open menu');
    }

    burger.addEventListener('click', function () {
      setOpen(!burger.classList.contains('is-active'));
    });
    // The burger is an <a role="button">, so make Enter/Space work from the keyboard too.
    burger.addEventListener('keydown', function (e) {
      if (e.key === 'Enter' || e.key === ' ') {
        e.preventDefault();
        setOpen(!burger.classList.contains('is-active'));
      }
    });
    document.addEventListener('keydown', function (e) {
      if (e.key === 'Escape') setOpen(false);
    });
  });

  // Placeholder links should not jump the page to the top.
  document.querySelectorAll('a[aria-disabled="true"]').forEach(function (link) {
    link.addEventListener('click', function (e) { e.preventDefault(); });
  });
});
