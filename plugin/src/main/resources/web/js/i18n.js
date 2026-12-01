export const MAC = /Mac|iPhone|iPad/.test(navigator.platform);

const STORED_KEY = 'taerra.language';

async function availableLanguages() {
    try {
        const response = await fetch('lang/index.json');
        const codes = response.ok ? await response.json() : [];
        const names = new Intl.DisplayNames('en', {type: 'language'});
        const languages = Object.create(null);
        for (const code of codes) {
            if (
                typeof code === 'string' &&
                /^(?:[a-z]{2,3}|[a-z]{5,8})$/.test(code) &&
                !Object.hasOwn(languages, code)
            ) {
                languages[code] = code === 'de' ? 'Deutsch' : names.of(code);
            }
        }
        if (Object.keys(languages).length) {
            return languages;
        }
    } catch {
        // The bundled languages remain available if discovery fails.
    }
    return {en: 'English'};
}

export const LANGUAGES = await availableLanguages();

function browserLanguage() {
    for (const tag of navigator.languages ?? [navigator.language]) {
        const base = tag.toLowerCase().split('-')[0];
        if (Object.hasOwn(LANGUAGES, base)) {
            return base;
        }
    }
    return Object.hasOwn(LANGUAGES, 'en') ? 'en' : Object.keys(LANGUAGES)[0];
}

function storedLanguage() {
    try {
        const code = localStorage.getItem(STORED_KEY);
        return Object.hasOwn(LANGUAGES, code) ? code : null;
    } catch {
        return null;
    }
}

function storeLanguage(code) {
    try {
        localStorage.setItem(STORED_KEY, code);
        return true;
    } catch {
        return false;
    }
}

export const defaultLanguage = storedLanguage() ?? browserLanguage();

export function hashLanguage(params) {
    const code = params.get('lang');
    return Object.hasOwn(LANGUAGES, code) ? code : defaultLanguage;
}

async function load(code) {
    try {
        const response = await fetch(`lang/${code}.json`);
        return response.ok ? await response.json() : {};
    } catch {
        return {};
    }
}

export const language = hashLanguage(new URLSearchParams(location.hash.slice(1)));
const [strings, fallback] = await Promise.all([load(language), language === 'en' ? {} : load('en')]);

export const numbers = new Intl.NumberFormat(language);
export const dates = new Intl.DateTimeFormat(language, {dateStyle: 'long'});
export const plurals = new Intl.PluralRules(language);

export function t(key, params = {}) {
    const template = strings[key] ?? fallback[key] ?? key;
    return template.replace(/\{(\w+)}/g, (match, name) => params[name] ?? match);
}

export function translatePage() {
    document.documentElement.lang = language;
    for (const element of document.querySelectorAll('[data-i18n]')) {
        element.textContent = t(element.dataset.i18n);
    }
    for (const element of document.querySelectorAll('[data-i18n-label]')) {
        element.setAttribute('aria-label', t(element.dataset.i18nLabel));
    }
    for (const element of document.querySelectorAll('[data-i18n-placeholder]')) {
        element.placeholder = t(element.dataset.i18nPlaceholder);
    }
    if (MAC) {
        for (const element of document.querySelectorAll('[aria-keyshortcuts^="Control+"]')) {
            element.setAttribute(
                'aria-keyshortcuts',
                element.getAttribute('aria-keyshortcuts').replace('Control+', 'Meta+')
            );
        }
    }
    const mod = t(MAC ? 'key.command' : 'key.control');
    for (const element of document.querySelectorAll('[data-i18n-title]')) {
        element.title = t(element.dataset.i18nTitle, {key: element.getAttribute('aria-keyshortcuts') ?? '', mod});
    }
}

export function setLanguage(code) {
    const params = new URLSearchParams(location.hash.slice(1));
    if (storeLanguage(code)) {
        params.delete('lang');
    } else {
        params.set('lang', code);
    }
    history.replaceState(null, '', `#${params}`);
    location.reload();
}

export function adoptLanguage(code) {
    if (!Object.hasOwn(LANGUAGES, code ?? '') || code === defaultLanguage || !storeLanguage(code)) {
        return;
    }
    if (!new URLSearchParams(location.hash.slice(1)).has('lang')) {
        location.reload();
    }
}
