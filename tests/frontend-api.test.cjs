const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');
const path = require('node:path');
const root = path.resolve(__dirname, '..');
const source = fs.readFileSync(path.join(root, 'frontend/assets/js/api.js'), 'utf8');

function client(base, respond) {
    const calls = [];
    const window = { APP_CONFIG: { API_BASE_URL: base }, MM: { session: { csrf_token: 'csrf' } } };
    vm.runInNewContext(source, {
        window, document: { body: { getAttribute: () => 'profile' } },
        fetch: async (url, options) => { calls.push({ url, options }); return respond(); }
    });
    return { api: window.MM_API, calls };
}
(async () => {
    const c = client('https://api.example.com/api/v1', () => ({ ok: true, status: 200, text: async () => '{"ok":true}' }));
    await c.api.post('accounts', { password: 'private' });
    assert.equal(c.calls[0].url, 'https://api.example.com/api/v1/accounts');
    assert.equal(c.calls[0].options.credentials, 'include');
    assert.equal(c.calls[0].options.headers['X-CSRF-TOKEN'], 'csrf');
    await c.api.snapshot();
    assert.match(c.calls[1].url, /workspace\?page=profile$/);

    const unconfigured = client('', () => { throw new Error('must not fetch'); });
    await assert.rejects(unconfigured.api.get('employees'), /Chưa cấu hình/);
    assert.equal(unconfigured.calls.length, 0);

    const denied = client('https://api.example.com/api/v1', () => ({ ok: false, status: 401, text: async () => '{"message":"Hết phiên"}' }));
    await assert.rejects(denied.api.get('employees'), e => e.status === 401 && e.message === 'Hết phiên');
    const invalid = client('https://api.example.com/api/v1', () => ({ ok: true, status: 200, text: async () => '<html>error</html>' }));
    await assert.rejects(invalid.api.get('employees'), /không hợp lệ/);
    const offline = client('https://api.example.com/api/v1', () => { throw new Error('offline'); });
    await assert.rejects(offline.api.get('employees'), /offline/);

    assert.equal(fs.existsSync(path.join(root, 'frontend/mock/data.json')), false);
    const login = fs.readFileSync(path.join(root,'frontend/login.php'),'utf8');
    assert.doesNotMatch(login, /123456|demoAccounts|account-chip/);
    const main = fs.readFileSync(path.join(root,'frontend/assets/js/main.js'),'utf8');
    assert.doesNotMatch(main, /localStorage\.setItem|mat_khau_demo/);
    assert.match(main, /auth\/session/);
    console.log('PASS: API routing, session/CSRF, missing config, 401, invalid JSON, offline, no mock credentials.');
})().catch(e => { console.error(e); process.exitCode = 1; });
