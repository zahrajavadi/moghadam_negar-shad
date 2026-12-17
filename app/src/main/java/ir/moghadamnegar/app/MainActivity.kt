package ir.moghadamnegar.app

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ContentValues
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import android.view.Gravity
import android.view.View
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.io.File

class MainActivity : Activity() {
    private lateinit var webView: WebView
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(246, 249, 247))
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val header = TextView(this).apply {
            text = "مقدم‌نگار ۱٫۲"
            textSize = 22f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(0, 105, 75))
            gravity = Gravity.CENTER
            setPadding(12, 14, 12, 14)
        }
        root.addView(header, LinearLayout.LayoutParams(-1, -2))

        val choices = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(8, 6, 8, 2)
        }
        choices.addView(makeButton("شاد") { openMessenger("https://web.shad.ir/") },
            LinearLayout.LayoutParams(0, 48, 1f))
        root.addView(choices)

        status = TextView(this).apply {
            text = "شاد را باز کن و با حساب خودت وارد شو."
            textSize = 13f
            setTextColor(Color.DKGRAY)
            setPadding(12, 7, 12, 7)
        }
        root.addView(status)

        webView = WebView(this)
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.settings.databaseEnabled = true
        webView.settings.loadsImagesAutomatically = true
        webView.settings.javaScriptCanOpenWindowsAutomatically = false
        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true)
        webView.addJavascriptInterface(ReportBridge(), "MoghadamBridge")
        webView.webChromeClient = WebChromeClient()
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                status.text = "شاد باز شد؛ وارد گروه شو و فهرست اعضا را باز کن."
                injectMoghadamNegar()
            }
        }
        root.addView(webView, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        openMessenger("https://web.shad.ir/")
    }

    private fun makeButton(label: String, action: () -> Unit): Button =
        Button(this).apply {
            text = label
            isAllCaps = false
            setOnClickListener { action() }
        }

    private fun openMessenger(url: String) {
        status.text = "در حال باز کردن شاد..."
        webView.visibility = View.VISIBLE
        webView.loadUrl(url)
    }

    inner class ReportBridge {
        @JavascriptInterface
        fun saveFile(fileName: String, mimeType: String, encoded: String): Boolean {
            return try {
                if (encoded.length > 20_000_000) return false
                val safeName = fileName.substringAfterLast('/').substringAfterLast('\\')
                    .replace(Regex("[^A-Za-z0-9._-]"), "_")
                    .ifBlank { "MoghadamNegar-export.bin" }
                val bytes = Base64.decode(encoded, Base64.DEFAULT)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, safeName)
                        put(MediaStore.Downloads.MIME_TYPE, mimeType)
                        put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/MoghadamNegar")
                        put(MediaStore.Downloads.IS_PENDING, 1)
                    }
                    val uri = contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                        ?: return false
                    contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                        ?: return false
                    val done = ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }
                    contentResolver.update(uri, done, null, null)
                } else {
                    val dir = getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: filesDir
                    val target = File(dir, safeName)
                    target.writeBytes(bytes)
                }
                runOnUiThread { Toast.makeText(this@MainActivity, "فایل در پوشه دانلودها ذخیره شد.", Toast.LENGTH_LONG).show() }
                true
            } catch (e: Exception) {
                runOnUiThread { Toast.makeText(this@MainActivity, "ذخیره فایل ناموفق بود: " + e.message, Toast.LENGTH_LONG).show() }
                false
            }
        }

        @JavascriptInterface
        fun showStatus(message: String) {
            runOnUiThread { status.text = message.take(180) }
        }
    }

    private fun injectMoghadamNegar() {
        val script = """
(function(){
  if(window.__moghadamNegar13Installed) {
    if(window.__moghadamNegarEnsure) window.__moghadamNegarEnsure();
    return;
  }
  window.__moghadamNegar13Installed=true;
  const DB_KEY='MoghadamNegar_DB_v1';
  function readDB(){try{return JSON.parse(localStorage.getItem(DB_KEY)||'{"groups":[]}')}catch(e){return {groups:[]}}}
  function writeDB(db){try{localStorage.setItem(DB_KEY,JSON.stringify(db));return true}catch(e){return false}}
  function visible(el){return !!(el&&el.getClientRects().length)}
  function currentGroupIdentity(){
    const selectors=['rb-chat-header .peer-title','[class*="chat-header"] .peer-title','header .peer-title','header [class*="peer-title"]','[class*="chat-info"] .peer-title','[class*="chat-info"] [class*="title"]','header [role="heading"]','[class*="chat-header"] [class*="title"]'];
    let name='';
    for(const s of selectors){
      const els=[...document.querySelectorAll(s)];
      const el=els.find(x=>visible(x)&&(x.innerText||x.textContent||'').trim());
      if(el){name=(el.innerText||el.textContent||'').trim().replace(/\\s+/g,' ').slice(0,120);if(name)break;}
    }
    const header=document.querySelector('rb-chat-header,[class*="chat-header"],header');
    let identity='';
    if(header){
      const node=header.closest('[data-peer-id],[data-id],[data-chat-id]')||header;
      identity=node.getAttribute('data-peer-id')||node.getAttribute('data-chat-id')||node.getAttribute('data-id')||'';
      if(!identity){
        const link=[...header.querySelectorAll('a[href]')].find(x=>visible(x));
        if(link)identity=link.getAttribute('href')||'';
      }
    }
    if(!identity){
      const u=new URL(location.href);
      identity=u.searchParams.get('peer')||u.searchParams.get('peer_id')||u.searchParams.get('chat_id')||u.hash||u.pathname;
    }
    identity=String(identity||'').trim();
    const key='shad:'+identity;
    if(!name)name=identity&&identity!=='/'?'گروه '+identity.slice(-32):'نام گروه تشخیص داده نشد';
    return {name,key};
  }
  function currentGroupName(){return currentGroupIdentity().name;}
  function findGroupRecord(db,identity){
    if(!Array.isArray(db.groups))db.groups=[];
    return db.groups.find(x=>x.key===identity.key)||db.groups.find(x=>!x.key&&x.name===identity.name);
  }
  function findMemberRows(){
    const roots=[...document.querySelectorAll('rb-chat-members,#rb-chat-members,[class*="chat-members"]')];
    for(const root of roots){
      const rows=[...root.querySelectorAll('ul.chatlist li.chatlist-chat')].filter(visible);
      if(rows.length)return rows;
    }
    return [];
  }
  function toAsciiDigits(s){return String(s||'').replace(/[۰-۹]/g,d=>'۰۱۲۳۴۵۶۷۸۹'.indexOf(d)).replace(/[٠-٩]/g,d=>'٠١٢٣٤٥٦٧٨٩'.indexOf(d));}
  function jalaliToGregorian(jy,jm,jd){
    jy+=1595;
    let days=-355668+365*jy+Math.floor(jy/33)*8+Math.floor((jy%33+3)/4)+jd+(jm<7?(jm-1)*31:(jm-7)*30+186);
    let gy=400*Math.floor(days/146097);days%=146097;
    if(days>36524){gy+=100*Math.floor(--days/36524);days%=36524;if(days>=365)days++;}
    gy+=4*Math.floor(days/1461);days%=1461;
    if(days>365){gy+=Math.floor((days-1)/365);days=(days-1)%365;}
    let gd=days+1;const leap=(gy%4===0&&gy%100!==0)||gy%400===0;
    const ml=[0,31,leap?29:28,31,30,31,30,31,31,30,31,30,31];let gm=1;
    while(gm<=12&&gd>ml[gm]){gd-=ml[gm];gm++;}
    return {gy,gm,gd};
  }
  function jalaliToday(now){
    try{
      const parts=new Intl.DateTimeFormat('en-u-ca-persian',{year:'numeric',month:'numeric',day:'numeric'}).formatToParts(now);
      const get=t=>Number(parts.find(p=>p.type===t)?.value||0);
      return {y:get('year'),m:get('month'),d:get('day')};
    }catch(e){return null;}
  }
  function parseShadDateLabel(label,now){
    const raw=toAsciiDigits(String(label||'').replace(/\u200c/g,' ').trim());
    if(!raw)return null;
    const today=jalaliToday(now);
    if(/امروز|today/i.test(raw))return new Date(now.getFullYear(),now.getMonth(),now.getDate());
    if(/دیروز|yesterday/i.test(raw))return new Date(now.getFullYear(),now.getMonth(),now.getDate()-1);
    const numeric=raw.match(/(13\d{2}|14\d{2})\s*[-/.]\s*(\d{1,2})\s*[-/.]\s*(\d{1,2})/);
    if(numeric){const g=jalaliToGregorian(+numeric[1],+numeric[2],+numeric[3]);return new Date(g.gy,g.gm-1,g.gd);}
    const months={'فروردین':1,'اردیبهشت':2,'خرداد':3,'تیر':4,'مرداد':5,'شهریور':6,'مهر':7,'آبان':8,'آذر':9,'دی':10,'بهمن':11,'اسفند':12};
    let month=0,day=0;
    for(const [name,num] of Object.entries(months)){
      if(raw.includes(name)){
        month=num;
        const before=raw.slice(0,raw.indexOf(name)),after=raw.slice(raw.indexOf(name)+name.length);
        const a=before.match(/(\d{1,2})\s*$/),b=after.match(/^\s*(\d{1,2})/);
        day=a?+a[1]:(b?+b[1]:0);break;
      }
    }
    const explicitYear=raw.match(/(13\d{2}|14\d{2})/);
    if(month&&day&&day<=31){
      const jy=explicitYear?+explicitYear[1]:(today?today.y:1405);
      const g=jalaliToGregorian(jy,month,day);
      return new Date(g.gy,g.gm-1,g.gd);
    }
    return null;
  }
  function parseShadTime(value){
    const s=toAsciiDigits(String(value||''));
    const m=s.match(/(?:^|\s)([01]?\d|2[0-3]):([0-5]\d)(?:[:٫.]([0-5]\d))?/);
    return m?{h:+m[1],m:+m[2],s:m[3]?+m[3]:0}:null;
  }
  function findActiveMessageRoot(){
    const roots=[...document.querySelectorAll('.bubbles-inner,.bubbles')].filter(visible);
    roots.sort((a,b)=>b.querySelectorAll('.bubble:not(.service) .time').length-a.querySelectorAll('.bubble:not(.service) .time').length);
    return roots[0]||null;
  }
  function collectGroupActivity(){
    const identity=currentGroupIdentity(),group=identity.name,now=new Date(),root=findActiveMessageRoot();
    if(!root)return {group,key:identity.key,status:'بررسی‌نشده',lastMessageAt:'',lastMessageRaw:'',checkedAt:now.toISOString(),messageEvidence:0,reason:'بخش پیام‌های شاد پیدا نشد'};
    const dateGroups=[...root.querySelectorAll('.bubbles-date-group')];
    const found=[];let parsedDateGroups=0,visibleBubbles=0;
    const indicators={educationalText:0,questions:0,homework:0,media:0,activeDays:0,totalMessages:0};
    dateGroups.forEach(dg=>{
      const dateNode=dg.querySelector('.bubble.service.is-date .bubble-content,.bubble.service.is-date');
      const dateLabel=(dateNode?.innerText||dateNode?.textContent||'').trim();
      const baseDate=parseShadDateLabel(dateLabel,now);
      if(baseDate)parsedDateGroups++;
      const bubbles=[...dg.querySelectorAll('.bubble:not(.service)')];
      if(bubbles.some(visible))indicators.activeDays++;
      bubbles.forEach(bubble=>{
        if(!visible(bubble))return;
        visibleBubbles++; indicators.totalMessages++;
        const rawText=String(bubble.innerText||bubble.textContent||'').replace(/\\s+/g,' ').trim();
        const hasMedia=!!bubble.querySelector('img,video,audio,[class*="document"],[class*="photo"],[class*="video"]');
        const eduCue=/(آموزش|درس|تمرین|تکلیف|سؤال|سوال|پاسخ|جزوه|کتاب|صفحه|نقشه|رسم|محاسبه|امتحان|پروژه|کاربرگ|فصل|حل کنید|یادگیری|آزمون)/i.test(rawText);
        if(eduCue)indicators.educationalText++;
        if(/[؟?]/.test(rawText)||/(چه کسی|چرا|چگونه|توضیح دهید|تعریف کنید|حل کنید)/.test(rawText))indicators.questions++;
        if(/تکلیف|تمرین|برای جلسه|تا جلسه|ارسال کنید|حل کنید|کار در منزل|فعالیت منزل/.test(rawText))indicators.homework++;
        if(hasMedia)indicators.media++;
        const timeNode=bubble.querySelector('.time');
        const timeRaw=(timeNode?.innerText||timeNode?.textContent||'').trim();
        const t=parseShadTime(timeRaw);
        if(!baseDate||!t)return;
        const date=new Date(baseDate.getFullYear(),baseDate.getMonth(),baseDate.getDate(),t.h,t.m,t.s);
        if(!isNaN(date.getTime()))found.push({date,raw:(dateLabel+' '+timeRaw).trim()});
      });
    });
    found.sort((a,b)=>b.date-a.date);
    const latest=found[0];
    const scores={educationalText:Math.min(30,indicators.educationalText*3),questions:Math.min(20,indicators.questions*4),homework:Math.min(20,indicators.homework*4),media:Math.min(15,indicators.media*3),continuity:Math.min(15,indicators.activeDays*3)};
    const educationalIndex=visibleBubbles?Object.values(scores).reduce((a,b)=>a+b,0):null;
    const indexConfidence=visibleBubbles>=5?'قابل محاسبه از پیام‌های قابل مشاهده':'داده کم؛ امتیاز موقت';
    if(!latest)return {group,key:identity.key,status:'بررسی‌نشده',lastMessageAt:'',lastMessageRaw:'',checkedAt:now.toISOString(),messageEvidence:found.length,visibleBubbles,parsedDateGroups,indicators,scores,educationalIndex,indexConfidence,reason:'تاریخ گروه پیام یا ساعت پیام قابل‌خواندن نبود'};
    const d=latest.date,sameDay=d.getFullYear()===now.getFullYear()&&d.getMonth()===now.getMonth()&&d.getDate()===now.getDate();
    return {group,key:identity.key,status:sameDay?'فعال امروز':'بدون پیام امروز در پیام‌های بارگذاری‌شده',lastMessageAt:d.toISOString(),lastMessageRaw:latest.raw,checkedAt:now.toISOString(),messageEvidence:found.length,visibleBubbles,parsedDateGroups,indicators,scores,educationalIndex,indexConfidence,reason:'شاخص بر اساس نشانه‌های متنی/رسانه‌ای و روزهای دارای پیام در محتوای بارگذاری‌شده محاسبه شد'};
  }
  function exportDiagnostics(){
    const visibleEls=[...document.querySelectorAll('body *')].filter(visible);
    const relevant=visibleEls.filter(el=>{
      const cl=String(el.className&&el.className.baseVal!==undefined?el.className.baseVal:el.className||'').toLowerCase();
      return /message|bubble|chat|history|time|date|conversation|peer/.test(cl);
    });
    const classCounts={};
    relevant.forEach(el=>{
      const cl=String(el.className&&el.className.baseVal!==undefined?el.className.baseVal:el.className||'').trim();
      if(cl)classCounts[cl]=(classCounts[cl]||0)+1;
    });
    const dateNodes=visibleEls.filter(el=>el.matches('time,[datetime],[data-timestamp],[title],[aria-label]') &&
      (el.matches('time,[datetime],[data-timestamp]') || /[0-2]?\d[:٫:][0-5]\d|13\d{2}|14\d{2}/.test([el.getAttribute('title'),el.getAttribute('aria-label'),el.innerText].filter(Boolean).join(' '))));
    const dateSamples=dateNodes.slice(0,80).map(el=>({
      tag:el.tagName,cls:String(el.className&&el.className.baseVal!==undefined?el.className.baseVal:el.className||'').slice(0,180),
      datetime:el.getAttribute('datetime'),timestamp:el.getAttribute('data-timestamp'),
      title:el.getAttribute('title'),aria:el.getAttribute('aria-label'),
      text:String(el.innerText||el.textContent||'').trim().slice(0,80)
    }));
    const containers=visibleEls.filter(el=>{
      const cl=String(el.className&&el.className.baseVal!==undefined?el.className.baseVal:el.className||'').toLowerCase();
      return /message|bubble|history|conversation/.test(cl);
    }).slice(0,60).map(el=>({
      tag:el.tagName,cls:String(el.className&&el.className.baseVal!==undefined?el.className.baseVal:el.className||'').slice(0,220),
      children:el.children.length,textLength:String(el.innerText||'').length,
      messageLike:el.querySelectorAll('[class*="message"],[class*="bubble"],[data-message-id]').length,
      timeLike:el.querySelectorAll('time,[datetime],[data-timestamp],[class*="time"],[class*="date"]').length
    }));
    const identity=currentGroupIdentity();
    const sidebarRoots=[...document.querySelectorAll('.chatlist,[class*="chatlist-container"],[class*="sidebar"]')].filter(visible);
    const sidebarSamples=[];
    const seenRows=new Set();
    sidebarRoots.forEach(root=>{
      [...root.querySelectorAll('li,a,[role="listitem"],[data-peer-id],[data-chat-id]')].filter(visible).forEach(el=>{
        if(sidebarSamples.length>=80||seenRows.has(el))return;
        const cls=String(el.className&&el.className.baseVal!==undefined?el.className.baseVal:el.className||'');
        const title=el.querySelector('.peer-title,[class*="peer-title"]');
        const label=(title?.innerText||title?.textContent||el.getAttribute('aria-label')||el.getAttribute('title')||'').trim().replace(/\\s+/g,' ').slice(0,100);
        const href=el.matches('a[href]')?el.getAttribute('href'):el.querySelector('a[href]')?.getAttribute('href');
        const peer=el.getAttribute('data-peer-id')||el.querySelector('[data-peer-id]')?.getAttribute('data-peer-id')||'';
        const chat=el.getAttribute('data-chat-id')||el.querySelector('[data-chat-id]')?.getAttribute('data-chat-id')||'';
        if(!label&&!href&&!peer&&!chat&&!/chatlist-chat|chat-item|peer/.test(cls))return;
        seenRows.add(el);
        const rootNode=el.closest('.chatlist,[class*="chatlist-container"],[class*="sidebar"]');
        sidebarSamples.push({tag:el.tagName,cls:cls.slice(0,180),label,href,peerId:peer,chatId:chat,
          dataId:el.getAttribute('data-id')||'',role:el.getAttribute('role')||'',
          parentClass:String(rootNode?.className||'').slice(0,160),
          rowClass:String(el.querySelector('[class*="last-message"],[class*="subtitle"],[class*="message"]')?.className||'').slice(0,100)});
      });
    });
    const report={version:'1.3-sidebar-diagnostic',url:location.origin+location.pathname,pageTitle:document.title,
      group:identity.name,groupKey:identity.key,visibleElementCount:visibleEls.length,
      relevantClassCounts:classCounts,sidebarRootCount:sidebarRoots.length,sidebarSamples,
      dateSamples,containers,scanResult:collectGroupActivity()};
    const payload=JSON.stringify(report,null,2);
    const b64=btoa(unescape(encodeURIComponent(payload)));
    const ok=window.MoghadamBridge&&MoghadamBridge.saveFile('MoghadamNegar-Diagnostics.json','application/json',b64);
    const result=document.getElementById('mn10-panel')?.querySelector('#mn10-result');
    if(result)result.innerHTML='<p><b>گزارش فنی ساخته شد.</b></p><p>عناصر قابل مشاهده: '+visibleEls.length+'</p><p>نمونه‌های تاریخ/ساعت: '+dateSamples.length+'</p><p>ساختارهای پیام: '+containers.length+'</p><p>گروه: '+escapeHtml(identity.name)+'</p><p>فایل در پوشه دانلودها ذخیره شد؛ محتوای پیام‌ها عمداً در گزارش قرار نگرفته است.</p>';
    if(!ok)alert('ذخیره گزارش فنی ناموفق بود.');
  }
  function collectMembers(){
    const rows=findMemberRows();
    const identity=currentGroupIdentity(), group=identity.name;
    const members=rows.map((row,index)=>{
      const nameEl=row.querySelector('.peer-title,[class*="peer-title"]');
      const lastEl=row.querySelector('.user-last-message,[class*="user-last-message"]');
      const name=(nameEl?.innerText||nameEl?.textContent||'').trim();
      const last=(lastEl?.innerText||lastEl?.textContent||'').trim();
      const online=!!row.querySelector('.status_online,[class*="status_online"]');
      return {index:index+1,name:name||('عضو '+(index+1)),status:online?'آنلاین':'آفلاین',lastSeen:last};
    });
    const checkedAt=new Date().toISOString();
    if(rows.length){
      const db=readDB(); if(!Array.isArray(db.groups))db.groups=[];
      let item=findGroupRecord(db,identity);
      if(!item){item={name:group,key:identity.key,members:[]};db.groups.push(item)}
      item.key=identity.key;
      item.members=members;item.checkedAt=checkedAt;
      item.onlineCount=members.filter(x=>x.status==='آنلاین').length;
      item.offlineCount=members.filter(x=>x.status==='آفلاین').length;
      writeDB(db);
    }
    return {group,key:identity.key,members,checkedAt};
  }
  function ensurePanel(){
    if(!document.body)return;
    if(document.getElementById('mn10-launcher'))return;
    const b=document.createElement('button');b.id='mn10-launcher';b.type='button';b.textContent='م';
    b.style.cssText='position:fixed;top:12px;left:12px;z-index:2147483647;width:48px;height:48px;border:2px solid #d8fff0;border-radius:15px;background:#007b55;color:white;font:bold 24px Tahoma;box-shadow:0 3px 12px #555';
    const p=document.createElement('div');p.id='mn10-panel';
    p.style.cssText='display:none;position:fixed;top:68px;left:8px;z-index:2147483647;width:min(330px,90vw);max-height:76vh;overflow:auto;background:#fff;color:#173b30;border:1px solid #9bcdb8;border-radius:14px;padding:13px;direction:rtl;font:13px Tahoma;box-shadow:0 4px 18px #555';
    p.innerHTML='<b style="font-size:18px;color:#00694b">مقدم‌نگار ۱٫۱</b><hr><div id="mn10-result">برای استخراج اعضا، وارد یک گروه شو و پنل اعضا را باز کن.</div><div style="display:grid;grid-template-columns:1fr 1fr;gap:7px;margin-top:10px"><button id="mn10-scan" type="button" style="padding:10px;border:0;border-radius:8px;background:#087b55;color:white">استخراج اعضا</button><button id="mn10-xlsx" type="button" style="padding:10px;border:0;border-radius:8px;background:#155b8a;color:white">خروجی Excel</button><button id="mn10-json" type="button" style="padding:10px;border:0;border-radius:8px;background:#52616b;color:white">پشتیبان JSON</button><button id="mn10-refresh" type="button" style="padding:10px;border:0;border-radius:8px;background:#e8f1ed;color:#173b30">به‌روزرسانی</button><button id="mn10-edu" type="button" style="grid-column:1/3;padding:10px;border:0;border-radius:8px;background:#00694b;color:white">شاخص فعالیت آموزشی</button><button id="mn10-debug" type="button" style="grid-column:1/3;padding:10px;border:0;border-radius:8px;background:#7b4ca0;color:white">گزارش فنی پیام‌های شاد</button></div><p style="font-size:11px;color:#8a5a00;background:#fff7e6;padding:8px;border-radius:8px;line-height:1.8">این نسخه اطلاعات اعضای قابل مشاهده در پنل اعضای گروه را استخراج می‌کند. وضعیت آنلاین/آفلاین اعضا، شاخص فعالیت آموزشی گروه نیست.</p>';
    document.body.appendChild(b);document.body.appendChild(p);
    b.addEventListener('click',()=>{p.style.display=p.style.display==='none'?'block':'none';renderSaved()});
    p.querySelector('#mn10-scan').addEventListener('click',scanNow);
    p.querySelector('#mn10-refresh').addEventListener('click',renderSaved);
    p.querySelector('#mn10-xlsx').addEventListener('click',exportXlsx);
    p.querySelector('#mn10-json').addEventListener('click',exportJson);
    p.querySelector('#mn10-debug').addEventListener('click',exportDiagnostics);
    p.querySelector('#mn10-edu').addEventListener('click',renderEducationalDashboard);
  }
  function renderSaved(){
    const p=document.getElementById('mn10-panel');if(!p)return;
    const db=readDB(),groups=Array.isArray(db.groups)?db.groups:[];
    const total=groups.reduce((n,g)=>n+(g.members||[]).length,0);
    p.querySelector('#mn10-result').innerHTML='<p>گروه‌های ثبت‌شده: <b>'+groups.length+'</b></p><p>اعضای ذخیره‌شده: <b>'+total+'</b></p><p>گروه جاری: '+escapeHtml(currentGroupName())+'</p><p style="font-size:11px;color:#667">برای ثبت، پنل اعضای همان گروه را باز کن و «استخراج اعضا» را بزن.</p>';
  }
  function escapeHtml(s){return String(s).replace(/[&<>"]/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;'}[c]))}
  function scanNow(){
    const result=document.getElementById('mn10-panel')?.querySelector('#mn10-result');
    const data=collectMembers();
    const activity=collectGroupActivity();
    const db=readDB();if(!Array.isArray(db.groups))db.groups=[];
    let saved=findGroupRecord(db,{name:data.group,key:data.key});if(!saved){saved={name:data.group,key:data.key,members:[]};db.groups.push(saved)}
    saved.key=data.key;
    saved.activity=activity;saved.lastMessageAt=activity.lastMessageAt;saved.activityStatus=activity.status;saved.activityCheckedAt=activity.checkedAt;
    if(!Array.isArray(saved.activityHistory))saved.activityHistory=[];
    const dayKey=new Date().toLocaleDateString('fa-IR');
    const dailyRecord={dayKey:dayKey,checkedAt:activity.checkedAt,score:activity.educationalIndex==null?null:activity.educationalIndex,indicators:activity.indicators||{},confidence:activity.indexConfidence||'داده ناکافی'};
    const oldDay=saved.activityHistory.findIndex(x=>x.dayKey===dayKey);
    if(oldDay>=0)saved.activityHistory[oldDay]=dailyRecord;else saved.activityHistory.push(dailyRecord);
    saved.activityHistory=saved.activityHistory.slice(-120);
    if(data.members.length){saved.members=data.members;saved.checkedAt=data.checkedAt;saved.onlineCount=data.members.filter(x=>x.status==='آنلاین').length;saved.offlineCount=data.members.length-saved.onlineCount;}
    writeDB(db);
    const online=data.members.filter(x=>x.status==='آنلاین').length,offline=data.members.length-online;
    const last=activity.lastMessageAt?new Date(activity.lastMessageAt).toLocaleString('fa-IR'):(activity.lastMessageRaw||'قابل تشخیص نیست');
    if(result)result.innerHTML='<div style="padding:10px;background:#e8f5ee;border-radius:10px;margin-bottom:8px"><div>شاخص فعالیت آموزشی</div><b style="font-size:28px;color:#087b55">'+(activity.educationalIndex==null?'نامشخص':activity.educationalIndex)+'/100</b><div style="font-size:11px">'+escapeHtml(activity.indexConfidence||'اطلاعات محدود')+'</div></div><p>نشانه آموزشی متنی: '+((activity.indicators||{}).educationalText||0)+'</p><p>پرسش‌ها: '+((activity.indicators||{}).questions||0)+' | نشانه تکلیف: '+((activity.indicators||{}).homework||0)+'</p><p>رسانه‌ها: '+((activity.indicators||{}).media||0)+' | روزهای فعالِ بارگذاری‌شده: '+((activity.indicators||{}).activeDays||0)+'</p><p>گروه: <b>'+escapeHtml(data.group)+'</b></p><p>وضعیت فعالیت: <b>'+activity.status+'</b></p><p>آخرین پیام: <b>'+escapeHtml(last)+'</b></p><p>نشانه‌های زمانی: '+activity.messageEvidence+'</p><hr><p>اعضای استخراج‌شده: <b>'+data.members.length+'</b></p><p>آنلاین: <b style="color:#087b55">'+online+'</b> | آفلاین: <b>'+offline+'</b></p><p>زمان بررسی: '+new Date(activity.checkedAt).toLocaleString('fa-IR')+'</p><p style="font-size:11px;color:#8a5a00">امتیاز تخمینی است؛ از پیام‌های بارگذاری‌شده و کلیدواژه‌ها/رسانه‌ها محاسبه می‌شود، نه تشخیص قطعی کیفیت تدریس یا هویت فرستنده.</p>';
    if(window.MoghadamBridge)MoghadamBridge.showStatus('بررسی گروه '+data.group+': '+activity.status);
  }

  function renderEducationalDashboard(){
    const db=readDB(),groups=Array.isArray(db.groups)?db.groups:[];
    const result=document.getElementById('mn10-panel')?.querySelector('#mn10-result');
    if(!result)return;
    const rows=groups.map(g=>{
      const h=Array.isArray(g.activityHistory)?g.activityHistory:[];
      const now=Date.now(),week=h.filter(x=>now-new Date(x.checkedAt).getTime()<=7*86400000),month=h.filter(x=>now-new Date(x.checkedAt).getTime()<=30*86400000);
      const avg=a=>{const valid=a.filter(x=>x.score!=null);return valid.length?Math.round(valid.reduce((n,x)=>n+Number(x.score),0)/valid.length):null;};
      return {name:g.name,score:g.activity?.educationalIndex,week:avg(week),month:avg(month),days:h.length,status:g.activity?.status||'بررسی‌نشده'};
    });
    result.innerHTML='<h3 style="color:#00694b">شاخص فعالیت آموزشی گروه‌ها</h3><p style="font-size:11px;color:#8a5a00">میانگین هفتگی/ماهانه فقط از روزهایی محاسبه می‌شود که واقعاً بررسی و ذخیره شده‌اند؛ روزهای بررسی‌نشده امتیاز صفر نمی‌گیرند.</p>'+
      (rows.length?rows.map(x=>'<div style="border:1px solid #d5e5dc;border-radius:9px;padding:9px;margin:7px 0"><b>'+escapeHtml(x.name)+'</b><p>امروز: <b>'+(x.score==null?'نامشخص':x.score+'/100')+'</b> | هفتگی: '+(x.week==null?'داده ندارد':x.week+'/100')+' | ماهانه: '+(x.month==null?'داده ندارد':x.month+'/100')+'</p><small>'+x.days+' روز ثبت‌شده | '+escapeHtml(x.status)+'</small></div>').join(''):'<p>هنوز گزارشی ثبت نشده است. ابتدا در هر گروه «به‌روزرسانی/استخراج» را اجرا کن.</p>');
  }
  function loadXlsx(){
    return new Promise((resolve,reject)=>{
      if(window.XLSX){resolve();return}
      const old=document.querySelector('script[data-mn-xlsx]');
      if(old){old.addEventListener('load',resolve,{once:true});old.addEventListener('error',reject,{once:true});return}
      const s=document.createElement('script');s.dataset.mnXlsx='1';s.src='https://cdn.jsdelivr.net/npm/xlsx@0.18.5/dist/xlsx.full.min.js';
      s.onload=resolve;s.onerror=()=>reject(new Error('کتابخانه Excel بارگذاری نشد؛ اینترنت را بررسی کن.'));document.head.appendChild(s);
    });
  }
  function toBase64(buffer){
    const bytes=new Uint8Array(buffer);let binary='';const step=0x8000;
    for(let i=0;i<bytes.length;i+=step)binary+=String.fromCharCode.apply(null,bytes.subarray(i,Math.min(i+step,bytes.length)));
    return btoa(binary);
  }
  function xmlEscape(v){return String(v??'').replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;').replace(/"/g,'&quot;').replace(/'/g,'&apos;')}
  function worksheet(name,rows){
    const body=rows.map((row,ri)=>'<Row>'+row.map(v=>'<Cell><Data ss:Type="'+(typeof v==='number'?'Number':'String')+'">'+xmlEscape(v)+'</Data></Cell>').join('')+'</Row>').join('');
    return '<Worksheet ss:Name="'+xmlEscape(name)+'"><Table>'+body+'</Table></Worksheet>';
  }
  function exportXlsx(){
    const db=readDB(),groups=Array.isArray(db.groups)?db.groups:[];
    if(!groups.length){alert('هنوز گروهی ثبت نشده است. ابتدا اعضای یک گروه را استخراج کن.');return}
    const summary=[['نام گروه','شاخص فعالیت آموزشی از ۱۰۰','وضعیت فعالیت امروز','تاریخ و ساعت آخرین پیام','تعداد اعضا','آنلاین','آفلاین','تعداد روزهای ثبت‌شده']];
    const detail=[['نام گروه','ردیف','نام عضو','وضعیت','آخرین وضعیت قابل مشاهده']];
    groups.forEach(g=>{
      const m=g.members||[];
      const a=g.activity||{};summary.push([g.name,a.educationalIndex??'نامشخص',a.status||g.activityStatus||'بررسی‌نشده',a.lastMessageAt?new Date(a.lastMessageAt).toLocaleString('fa-IR'):(g.lastMessageAt||'ثبت نشده'),m.length,g.onlineCount||0,g.offlineCount||0,(g.activityHistory||[]).length]);
      m.forEach((x,i)=>detail.push([g.name,i+1,x.name,x.status,x.lastSeen||'']));
    });
    const xml='<?xml version="1.0" encoding="UTF-8"?><?mso-application progid="Excel.Sheet"?><Workbook xmlns="urn:schemas-microsoft-com:office:spreadsheet" xmlns:ss="urn:schemas-microsoft-com:office:spreadsheet">'+worksheet('خلاصه گروه‌ها',summary)+worksheet('اعضای گروه‌ها',detail)+'</Workbook>';
    const b64=btoa(unescape(encodeURIComponent(xml)));
    const ok=window.MoghadamBridge&&MoghadamBridge.saveFile('MoghadamNegar-Report.xls','application/vnd.ms-excel',b64);
    if(!ok)alert('ذخیره فایل انجام نشد.');
  }
  function exportJson(){
    const text=JSON.stringify(readDB(),null,2);
    const b64=btoa(unescape(encodeURIComponent(text)));
    const ok=window.MoghadamBridge&&MoghadamBridge.saveFile('MoghadamNegar-Backup.json','application/json',b64);
    if(!ok)alert('ذخیره پشتیبان انجام نشد.');
  }
  window.__moghadamNegarEnsure=ensurePanel;
  ensurePanel();
  const observer=new MutationObserver(()=>{if(!document.getElementById('mn10-launcher'))ensurePanel()});
  observer.observe(document.documentElement,{childList:true,subtree:true});
})();
        """.trimIndent()
        webView.evaluateJavascript(script, null)
    }

    @Deprecated("Deprecated in Android")
    override fun onBackPressed() {
        if (::webView.isInitialized && webView.canGoBack()) webView.goBack()
        else super.onBackPressed()
    }
}
