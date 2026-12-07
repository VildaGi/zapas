// Вызывается, когда сервер ответил 401 на обычный запрос (сессия истекла). Задаётся в action.js.
var onUnauthorized = null;

function apiFetch(path, opts) {
    opts = opts || {};
    opts.headers = Object.assign({ 'Content-Type': 'application/json' }, opts.headers || {});
    if (opts.body && typeof opts.body !== 'string') opts.body = JSON.stringify(opts.body);
    return fetch(API_BASE + path, opts).then(function (r) {
        if (r.status === 204) return null;
        var ct = r.headers.get('Content-Type') || '';
        var parse = ct.indexOf('json') >= 0 ? r.json() : r.text();
        return parse.then(function (data) {
            if (!r.ok) {
                var msg = (data && data.message) || (typeof data === 'string' && data) || 'HTTP ' + r.status;
                var err = new Error(msg);
                err.status = r.status;
                err.body = data;
                // 401 на /auth/* — это ошибка входа, а не истёкшая сессия
                if (r.status === 401 && path.indexOf('/auth/') !== 0 && typeof onUnauthorized === 'function') {
                    onUnauthorized();
                }
                throw err;
            }
            return data;
        });
    });
}

// Все методы, кроме log, возвращают актуальное состояние целиком.
var API = {
    me:        function ()         { return apiFetch('/auth/me'); },
    login:     function (e, p)     { return apiFetch('/auth/login',    { method: 'POST', body: { email: e, password: p } }); },
    register:  function (e, p)     { return apiFetch('/auth/register', { method: 'POST', body: { email: e, password: p } }); },
    logout:    function ()         { return apiFetch('/auth/logout',   { method: 'POST' }); },
    getState:  function ()         { return apiFetch('/state'); },
    addItem:   function (body)     { return apiFetch('/items', { method: 'POST', body: body }); },
    patchItem: function (id, body) { return apiFetch('/items/' + id, { method: 'PATCH', body: body }); },
    delItem:   function (id)       { return apiFetch('/items/' + id, { method: 'DELETE' }); },
    bought:    function (id)       { return apiFetch('/items/' + id + '/bought', { method: 'POST' }); },
    sudden:    function (id)       { return apiFetch('/items/' + id + '/sudden', { method: 'POST' }); },
    addList:   function (body)     { return apiFetch('/list', { method: 'POST', body: body }); },
    patchList: function (id, body) { return apiFetch('/list/' + id, { method: 'PATCH', body: body }); },
    delList:   function (id)       { return apiFetch('/list/' + id, { method: 'DELETE' }); },
    clearList: function ()         { return apiFetch('/list/clear', { method: 'POST' }); },
    log:       function (body)     { return apiFetch('/log', { method: 'POST', body: body }); },
    setOffset: function (offset)   { return apiFetch('/time', { method: 'POST', body: { offset: offset } }); },
    reset:     function ()         { return apiFetch('/reset', { method: 'POST' }); },

    // Подсказка «уточнить срок»: не предлагать это значение снова
    dismissSuggestion: function (id) { return apiFetch('/items/' + id + '/suggestion/dismiss', { method: 'POST' }); },

    // История покупок: {q?, itemId?, limit?, offset?} → {items, hasMore}
    purchases: function (p) {
        var qs = [];
        Object.keys(p || {}).forEach(function (k) {
            if (p[k] !== null && p[k] !== undefined && p[k] !== '') qs.push(k + '=' + encodeURIComponent(p[k]));
        });
        return apiFetch('/purchases' + (qs.length ? '?' + qs.join('&') : ''));
    },

    // Настройки уведомлений
    getSettings:   function ()     { return apiFetch('/settings'); },
    patchSettings: function (body) { return apiFetch('/settings', { method: 'PATCH', body: body }); },

    // Web Push
    pushSubscribe:   function (sub) { return apiFetch('/push/subscribe',   { method: 'POST', body: sub }); },
    pushUnsubscribe: function (ep)  { return apiFetch('/push/unsubscribe', { method: 'POST', body: { endpoint: ep } }); },

    // Общий дом
    invite:             function ()    { return apiFetch('/invitations', { method: 'POST' }); },
    acceptInvite:       function (tok) { return apiFetch('/invitations/' + encodeURIComponent(tok) + '/accept', { method: 'POST' }); },
    setActiveHousehold: function (id)  { return apiFetch('/auth/me', { method: 'PATCH', body: { activeHouseholdId: id } }); }
};
