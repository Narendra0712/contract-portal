// Small progressive enhancements. Every page still works without this file.
(function () {
    'use strict';

    // Result table: select-all, live count, enable/disable the e-mail button, confirm before sending.
    var form = document.querySelector('[data-select-form]');
    if (form) {
        var boxes = Array.prototype.slice.call(form.querySelectorAll('input[name="selected"]'));
        var all = form.querySelector('[data-select-all]');
        var send = form.querySelector('[data-send]');
        var count = form.querySelector('[data-count]');

        var update = function () {
            var n = boxes.filter(function (b) { return b.checked; }).length;
            if (count) {
                count.textContent = n === 0 ? 'No documents selected'
                    : n + (n === 1 ? ' document selected' : ' documents selected');
            }
            if (send) { send.disabled = n === 0; }
            if (all) {
                all.checked = n > 0 && n === boxes.length;
                all.indeterminate = n > 0 && n < boxes.length;
            }
        };

        boxes.forEach(function (b) { b.addEventListener('change', update); });
        if (all) {
            all.addEventListener('change', function () {
                boxes.forEach(function (b) { b.checked = all.checked; });
                update();
            });
        }
        form.addEventListener('submit', function (e) {
            var n = boxes.filter(function (b) { return b.checked; }).length;
            var msg = 'E-mail ' + n + (n === 1 ? ' document' : ' documents') + ' to the address on file?';
            if (!window.confirm(msg)) { e.preventDefault(); }
        });
        update();
    }
})();
