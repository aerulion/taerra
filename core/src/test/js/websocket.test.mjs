import assert from 'node:assert/strict';
import {beforeEach, mock, test} from 'node:test';

const HIDDEN_MILLIS = 120000;

mock.timers.enable({apis: ['setTimeout', 'setInterval', 'Date']});

class FakeDocument extends EventTarget {
    hidden = false;
    #node = {dataset: {}, textContent: ''};
    querySelector = () => this.#node;
    getElementById = () => this.#node;

    show(shown) {
        this.hidden = !shown;
        this.dispatchEvent(new Event('visibilitychange'));
    }
}

class FakeSocket {
    static OPEN = 1;
    static all = [];
    readyState = 0;
    sent = [];

    constructor() {
        FakeSocket.all.push(this);
    }

    open() {
        this.readyState = 1;
        this.onopen();
    }

    send(text) {
        this.sent.push(JSON.parse(text).type);
    }

    receive(message) {
        this.onmessage({data: JSON.stringify(message)});
    }

    close() {
        this.readyState = 3;
        queueMicrotask(() => this.onclose());
    }
}

const document = new FakeDocument();
const window = new EventTarget();
Object.assign(globalThis, {
    document,
    location: {hash: '', href: 'http://localhost/'},
    WebSocket: FakeSocket,
    fetch: async () => ({ok: false}),
    addEventListener: window.addEventListener.bind(window)
});
const {wsManager} = await import('../../main/resources/web/js/websocket.js');

const events = [];
for (const type of ['players', 'connect', 'disconnect', 'status']) {
    wsManager.on(type, (message) => events.push(message?.state ?? type));
}
const latest = () => FakeSocket.all.at(-1);

beforeEach(() => {
    document.hidden = false;
    wsManager.wake();
    wsManager.reconnect();
    latest().open();
    events.length = 0;
    FakeSocket.all.splice(0, FakeSocket.all.length - 1);
});

test('a long hidden tab lets go of its socket and starts afresh when shown', async () => {
    const old = latest();
    document.show(false);
    mock.timers.tick(HIDDEN_MILLIS);
    await null;
    assert.equal(old.readyState, 3);
    assert.deepEqual(events, ['disconnect']);
    wsManager.reconnect();
    assert.equal(FakeSocket.all.length, 1);
    document.show(true);
    assert.equal(FakeSocket.all.length, 2);
    latest().open();
    assert.deepEqual(events, ['disconnect', 'connecting', 'connected', 'connect']);
});

test('messages held back while the tab was frozen are dropped', () => {
    const old = latest();
    document.show(false);
    mock.timers.setTime(Date.now() + HIDDEN_MILLIS * 60);
    old.receive({type: 'players'});
    document.show(true);
    old.receive({type: 'players'});
    assert.ok(!events.includes('players'));
    latest().open();
    latest().receive({type: 'players'});
    assert.equal(events.at(-1), 'players');
});

test('a short look at another tab keeps the socket', () => {
    document.show(false);
    for (let waited = 0; waited < HIDDEN_MILLIS / 2; waited += 20000) {
        mock.timers.tick(20000);
        latest().receive({type: 'pong'});
    }
    document.show(true);
    mock.timers.tick(20000);
    assert.equal(FakeSocket.all.length, 1);
    assert.equal(latest().readyState, 1);
});

test('a socket that stays silent is replaced', () => {
    mock.timers.tick(20000);
    assert.deepEqual(latest().sent, ['ping']);
    mock.timers.tick(40000);
    assert.equal(FakeSocket.all.length, 2);
});
