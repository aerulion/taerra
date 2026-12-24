import {t} from './i18n.js';

const MAX_RECONNECT_DELAY = 30000;
const KEEP_ALIVE_MILLIS = 20000;
const SILENT_MILLIS = 50000;
const HIDDEN_MILLIS = 120000;

class WebSocketManager {
    constructor() {
        this.ws = null;
        this.desiredWorld = null;
        this.reconnectAttempts = 0;
        this.reconnectTimer = null;
        this.listeners = new Map();
        this.heard = 0;
        this.hiddenAt = null;
        this.hiddenTimer = null;
        setInterval(() => this.keepAlive(), KEEP_ALIVE_MILLIS);

        document.addEventListener('visibilitychange', () => (document.hidden ? this.hide() : this.wake()));
        document.addEventListener('freeze', () => this.suspend());
        addEventListener('online', () => !document.hidden && !this.connected && this.connect());
        if (document.hidden) {
            this.hide();
        }
    }

    get suspended() {
        return this.hiddenAt !== null && Date.now() - this.hiddenAt >= HIDDEN_MILLIS;
    }

    hide() {
        this.hiddenAt ??= Date.now();
        clearTimeout(this.hiddenTimer);
        this.hiddenTimer = setTimeout(() => this.suspend(), HIDDEN_MILLIS);
    }

    suspend() {
        this.hiddenAt = Math.min(this.hiddenAt ?? Infinity, Date.now() - HIDDEN_MILLIS);
        clearTimeout(this.reconnectTimer);
        this.drop();
        this.emit('disconnect');
    }

    wake() {
        const suspended = this.suspended;
        clearTimeout(this.hiddenTimer);
        this.hiddenAt = null;
        if (suspended) {
            this.reconnect();
        } else if (!this.connected) {
            this.connect();
        }
    }

    keepAlive() {
        if (this.connected && Date.now() - this.heard > SILENT_MILLIS) {
            this.reconnect();
        } else {
            this.send({type: 'ping'});
        }
    }

    get connected() {
        return this.ws?.readyState === WebSocket.OPEN;
    }

    connect() {
        clearTimeout(this.reconnectTimer);
        if (this.suspended || (this.ws && this.ws.readyState <= WebSocket.OPEN)) {
            return;
        }
        this.updateStatus('connecting', t('status.connecting'));
        const ws = new WebSocket(new URL('ws', location.href).href.replace(/^http/, 'ws'));
        this.ws = ws;

        ws.onopen = () => {
            this.reconnectAttempts = 0;
            this.heard = Date.now();
            if (this.desiredWorld) {
                this.send({type: 'subscribe', world: this.desiredWorld});
            }
            this.updateStatus('connected', t('status.connected'));
            this.emit('connect');
        };

        ws.onclose = () => {
            if (this.ws !== ws) {
                return;
            }
            this.emit('disconnect');
            this.scheduleReconnect();
        };

        ws.onmessage = (event) => {
            if (this.ws !== ws || this.suspended) {
                return;
            }
            this.heard = Date.now();
            let message;
            try {
                message = JSON.parse(event.data);
            } catch (error) {
                console.error('Failed to parse message:', error);
                return;
            }
            this.emit(message.type, message);
        };
    }

    drop() {
        const ws = this.ws;
        this.ws = null;
        ws?.close();
    }

    reconnect() {
        this.drop();
        this.connect();
    }

    subscribe(world) {
        this.desiredWorld = world;
        this.send({type: 'subscribe', world});
    }

    send(message) {
        if (this.connected) {
            this.ws.send(JSON.stringify(message));
        }
    }

    scheduleReconnect() {
        this.reconnectAttempts++;
        const delay = Math.min(MAX_RECONNECT_DELAY, 1000 * 1.5 ** (this.reconnectAttempts - 1));
        const countdown = (seconds) => {
            if (seconds === 0) {
                this.connect();
                return;
            }
            this.updateStatus('disconnected', t('status.disconnected'), t('status.retry', {seconds}), seconds);
            this.reconnectTimer = setTimeout(() => countdown(seconds - 1), 1000);
        };
        countdown(Math.max(1, Math.round(delay / 1000)));
    }

    updateStatus(state, text, retry = '', seconds = 0) {
        this.emit('status', {state, seconds});
        document.querySelector('.status__dot').dataset.state = state;
        const status = document.getElementById('status-text');
        if (status.textContent !== text) {
            status.textContent = text;
        }
        document.getElementById('status-retry').textContent = retry;
    }

    on(event, callback) {
        if (!this.listeners.has(event)) {
            this.listeners.set(event, []);
        }
        this.listeners.get(event).push(callback);
    }

    emit(event, data) {
        this.listeners.get(event)?.forEach((callback) => callback(data));
    }
}

export const wsManager = new WebSocketManager();
