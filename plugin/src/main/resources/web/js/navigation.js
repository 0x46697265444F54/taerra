import {DivIcon, LatLng, LayerGroup, Marker, Polyline} from '../vendor/leaflet/leaflet.js';
import {accountManager} from './account.js';
import {numbers, t} from './i18n.js';
import {mapManager, pixelPath} from './map.js';
import {wsManager} from './websocket.js';

const $ = (id) => document.getElementById(id);

const X_OUTLINE = [
    [0, 0, 3, 1],
    [4, 0, 3, 1],
    [0, 1, 1, 1],
    [3, 1, 1, 1],
    [6, 1, 1, 1],
    [0, 2, 1, 1],
    [6, 2, 1, 1],
    [1, 3, 1, 1],
    [5, 3, 1, 1],
    [0, 4, 1, 1],
    [6, 4, 1, 1],
    [0, 5, 1, 1],
    [3, 5, 1, 1],
    [6, 5, 1, 1],
    [0, 6, 3, 1],
    [4, 6, 3, 1]
];
const X_BODY = [
    [1, 1, 2, 1],
    [4, 1, 2, 1],
    [1, 2, 5, 1],
    [2, 3, 3, 1],
    [1, 4, 5, 1],
    [1, 5, 2, 1],
    [4, 5, 2, 1]
];

export const TARGET_SVG = `<svg viewBox="0 0 7 7" width="21" height="21" aria-hidden="true" shape-rendering="crispEdges">
<path d="${pixelPath(X_OUTLINE)}" fill="#111"/><path d="${pixelPath(X_BODY)}" fill="currentColor"/></svg>`;

// Screen pixels kept clear around each end, so the line never runs under a marker.
const PLAYER_GAP = 18;
const TARGET_GAP = 14;

class NavigationManager {
    constructor() {
        this.target = null;
        this.world = null;
        this.marker = null;
        this.onShow = null;
        this.players = null;
        this.line = null;
        this.badge = null;
    }

    initialize() {
        $('navigation-icon').innerHTML = TARGET_SVG;
        $('navigation-show').addEventListener('click', () => this.target && this.onShow?.(this.target));
        $('navigation-stop').addEventListener('click', () => void this.navigate(null));
        wsManager.on('navigation', (message) => this.apply(message.target ?? null));
        wsManager.on('connect', () => void this.load());
        mapManager.getMap().createPane('navigation').style.zIndex = 540;
        mapManager.getMap().createPane('navigation-badge').style.zIndex = 545;
        mapManager.getMap().on('zoomend', () => this.trace());
    }

    async load() {
        if (!accountManager.canNavigate()) {
            this.apply(null);
            return;
        }
        try {
            const response = await fetch('api/navigation');
            this.apply(response.status === 200 ? await response.json() : null);
        } catch (error) {
            console.error('Failed to load the navigation:', error);
        }
    }

    async navigate(target) {
        if (!accountManager.canNavigate()) {
            return false;
        }
        try {
            const response = await fetch(
                'api/navigation',
                target
                    ? {method: 'PUT', headers: {'Content-Type': 'application/json'}, body: JSON.stringify(target)}
                    : {method: 'DELETE'}
            );
            if (response.ok) {
                this.apply(target);
            }
            return response.ok;
        } catch {
            return false;
        }
    }

    apply(target) {
        if (!accountManager.canNavigate()) {
            target = null;
        }
        this.target = target;
        $('navigation').hidden = !target;
        if (target) {
            $('navigation').style.setProperty('--marker', target.color);
            $('navigation-text').textContent = t('navigation.to', {name: target.label});
        }
        this.redraw();
        this.trace();
    }

    setWorld(world) {
        this.world = world;
        this.redraw();
        this.trace();
    }

    redraw() {
        this.marker?.remove();
        this.marker = null;
        const target = this.target;
        if (!target || target.player || target.world !== this.world) {
            return;
        }
        const body = document.createElement('div');
        body.className = 'navigation-target';
        body.style.color = target.color;
        body.innerHTML = TARGET_SVG;
        this.marker = new Marker(mapManager.blockToLatLng(target.x, target.z, target.y ?? undefined), {
            pane: 'waypoints',
            interactive: false,
            icon: new DivIcon({
                className: 'navigation-target-icon',
                html: body,
                iconSize: [21, 21],
                iconAnchor: [10, 10]
            })
        }).addTo(mapManager.getMap());
    }

    ends() {
        const target = this.target;
        const players = this.players;
        const me = players?.entries.get(accountManager.ownUuid());
        if (!target || !me || !Number.isFinite(me.player.x) || me.player.world !== this.world) {
            return null;
        }
        if (target.player) {
            const other = players.entries.get(target.player);
            if (!other || !Number.isFinite(other.player.x) || other.player.world !== this.world) {
                return null;
            }
            return {me, from: me.marker.getLatLng(), to: other.marker.getLatLng(), goal: other.player};
        }
        if (target.world !== this.world) {
            return null;
        }
        return {
            me,
            from: me.marker.getLatLng(),
            to: mapManager.blockToLatLng(target.x, target.z, target.y ?? undefined),
            goal: target
        };
    }

    trace() {
        const ends = this.ends();
        if (!ends) {
            this.line?.remove();
            this.badge?.remove();
            this.line = this.badge = null;
            return;
        }
        const {me, from, to, goal} = ends;
        const blocks = Math.round(Math.hypot(goal.x - me.player.x, goal.z - me.player.z));
        const text = t('navigation.distance', {distance: numbers.format(blocks)});
        const map = mapManager.getMap();
        if (!this.line) {
            const shared = {pane: 'navigation', interactive: false, lineCap: 'butt', lineJoin: 'miter'};
            this.line = new LayerGroup([
                new Polyline([from, to], {...shared, className: 'navigation-line__edge', weight: 6}),
                new Polyline([from, to], {...shared, className: 'navigation-line', weight: 2, dashArray: '6 6'})
            ]).addTo(map);
            this.badge = new Marker(from, {
                pane: 'navigation-badge',
                interactive: false,
                keyboard: false,
                icon: new DivIcon({className: 'navigation-distance', html: '<span></span>', iconSize: null})
            }).addTo(map);
        }
        const start = map.latLngToLayerPoint(from);
        const end = map.latLngToLayerPoint(to);
        const length = start.distanceTo(end);
        const gap = (this.target.player ? PLAYER_GAP : TARGET_GAP) + PLAYER_GAP;
        const along = (pixels) => map.layerPointToLatLng(start.add(end.subtract(start).multiplyBy(pixels / length)));
        const trimmed =
            length > gap ? [along(PLAYER_GAP), along(length - (this.target.player ? PLAYER_GAP : TARGET_GAP))] : [];
        this.line.eachLayer((layer) => {
            layer.setLatLngs(trimmed);
            layer.getElement()?.style.setProperty('--marker', this.target.color);
        });
        const mid = new LatLng((from.lat + to.lat) / 2, (from.lng + to.lng) / 2);
        this.badge.setLatLng(mid);
        const body = this.badge.getElement();
        if (body) {
            body.firstChild.textContent = text;
            body.hidden = length < gap + 64;
        }
    }
}

export const navigationManager = new NavigationManager();
