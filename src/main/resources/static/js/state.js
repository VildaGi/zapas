// Состояние приходит с сервера (GET /api/state); здесь только копия для отрисовки.
var DAY = 864e5;

var tab = 'stock';
var loaded = false;      // первое состояние получено
var loadError = null;    // текст ошибки первой загрузки
function emptyState() {

    return { offset: 0, items: [], list: [], log: { surprise: [], reminders: 0, prevented: 0 }, fresh: [] };
}
var S = emptyState();
var settings = null;
var VAPID_PUBLIC_KEY = '';

// Авторизация
var user = null;         // {id, email} или null
var authChecked = false; // /api/auth/me уже спросили
var authMode = 'login';  // 'login' | 'register'
var authError = '';
var authEmail = '';
var authBusy = false;

// Режим редактирования: {t:'s'|'l', id} или null. Не теряется при refresh.
var edit = null;

// Клиентские дополнения к позициям списка: { [listItemId]: {q, u, c} }.
// Бэкенд пока не хранит quantity/unit/note в list_items через API —
// держим их локально, чтобы UI и share работали как в артефакте.
var legacyChecked = false;  // перенос старых заметок из localStorage уже пробовали в этой сессии

// Количество, единица и заметка позиции приходят с сервера
function detailsOf(l) {
    return { q: l.quantity == null ? '' : l.quantity, u: l.unit || 'шт', c: l.note || '' };
}

// Время «как на сервере»: реальное + тестовое смещение в днях
function now() {
    return Date.now() + S.offset * DAY;
}

function daysLeft(i) {
    return Math.ceil(i.total - (now() - i.start) / DAY);
}

function status(i) {
    var d = daysLeft(i);
    return d <= 0 ? 'out' : d <= i.thr ? 'soon' : 'ok';
}

function byId(id) {
    return S.items.filter(function (i) { return i.id === id; })[0];
}

function listById(id) {
    return S.list.filter(function (l) { return l.id === id; })[0];
}
// Настройки пользователя: GET /api/settings (пока бэка нет — null, не падает)
function loadSettings() {
    if (!user) return;


    // ВРЕМЕННАЯ ЗАГЛУШКА (пока бэк не готов)

   /* settings = {
        notif_enabled: true,
        daily_limit: 5,
        quiet_start: '22:00',
        quiet_end: '08:00',
        push_subscribed: false,
        // Тестовый публичный ключ VAPID (чтобы кнопка "Включить" не падала сразу)
        push_public_key: 'BEl62iUYgUivxIkv69yViEuiBIa-Ib9-SkvMeAtA3LFgDzkrxZJjSgSnfckjBJuBkr3qBUYIHBQFLXYp5Nksh8U'
    };

    VAPID_PUBLIC_KEY = settings.push_public_key;
    render();КОД*/


    // ОРИГИНАЛЬНЫЙ КОД (раскомментировать, когда бэк будет готов)
    API.getSettings().then(function (s) {
        settings = s;
        if (s && s.push_public_key) VAPID_PUBLIC_KEY = s.push_public_key;
        render();
    }).catch(function () { settings = null; render(); });
}