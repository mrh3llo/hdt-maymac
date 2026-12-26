// Chỉ chạy trên bộ seed kiểm thử localhost; không dùng cookie jar này thay kiểm thử browser.
const assert=require('node:assert/strict');
const fs=require('node:fs');
const path=require('node:path');
const vm=require('node:vm');
const source=fs.readFileSync(path.join(__dirname,'../frontend/assets/js/api.js'),'utf8');
const base='http://127.0.0.1:8081/api/v1';
const origin='http://127.0.0.1:8080';
(async()=>{
    assert.equal((await fetch(base+'/health')).status,200);
    for(const [username,role] of Object.entries({test_admin:'ADMIN',test_hr:'HR',test_ketoan:'KE_TOAN',test_totruong:'TO_TRUONG',test_kcs:'KCS',test_nhanvien:'NHAN_VIEN'})){
        let cookie='',last;
        const window={APP_CONFIG:{API_BASE_URL:base},MM:{session:{}}};
        vm.runInNewContext(source,{window,AbortController,setTimeout,clearTimeout,document:{body:{getAttribute:k=>k==='data-public'?'1':'dashboard'}},
            fetch:async(url,options)=>{
                const response=await fetch(url,{...options,headers:{...options.headers,Origin:origin,...(cookie?{Cookie:cookie}:{})}});
                last=response;
                const value=response.headers.get('set-cookie');if(value)cookie=value.split(';')[0];
                assert.equal(response.headers.get('access-control-allow-origin'),origin);
                return response;
            }});
        const api=window.MM_API;
        const bootstrap=await api.request('GET','/auth/csrf');
        assert.match(last.headers.get('set-cookie'),/HttpOnly/i);
        assert.match(last.headers.get('set-cookie'),/SameSite=Lax/i);
        const oldCookie=cookie;
        window.MM.session={csrf_token:bootstrap.csrf_token};
        const identity=await api.request('POST','/auth/login',{username,password:'MayMac@Test2026!'});
        assert.equal(identity.vai_tro,role);assert.ok(cookie!==oldCookie,'Login phải đổi session ID');
        assert.ok(identity.csrf_token!==bootstrap.csrf_token,'Login phải xoay CSRF');
        window.MM.session=identity;
        assert.equal((await api.request('GET','/auth/session')).vai_tro,role);
        const data=await api.snapshot();assert.ok(Array.isArray(data.employees));
        assert.ok(!JSON.stringify(data).includes('mat_khau_hash'),'Không lộ hash');
        if(role==='NHAN_VIEN'){
            await assert.rejects(api.get('accounts'),e=>e.status===403);
            const payslips=await api.get('payslips');assert.equal(payslips.length,1);
            assert.equal(payslips[0].ma_nv,identity.ma_nv);
        }
        await api.request('POST','/auth/logout');
        await assert.rejects(api.request('GET','/auth/session'),e=>e.status===401);
    }
    let count=0;
    for(const file of fs.readdirSync(path.join(__dirname,'../frontend/pages')).filter(f=>f.endsWith('.php'))){
        const response=await fetch(origin+'/maymac/pages/'+file);assert.equal(response.status,200);
        const html=await response.text();assert.ok(html.includes('/maymac/assets/'));
        for(const match of html.matchAll(/<script\b[^>]*>([\s\S]*?)<\/script>/g))if(match[1].trim())new vm.Script(match[1],{filename:file});
        count++;
    }
    assert.equal(count,15);
    console.log('PASS HTTP local: client API thật, 6 vai trò, đổi session/CSRF, logout, CORS và 15 trang /maymac/. Chưa kiểm tra DOM/cookie cross-site trong browser.');
})().catch(error=>{console.error(error.message);process.exitCode=1;});
