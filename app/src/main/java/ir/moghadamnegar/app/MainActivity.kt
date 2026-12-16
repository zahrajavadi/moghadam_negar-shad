package ir.moghadamnegar.app

import android.annotation.SuppressLint
import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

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
            text = "مقدم‌نگار ۰٫۹"
            textSize = 22f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(0, 105, 75))
            gravity = Gravity.CENTER
            setPadding(12, 16, 12, 16)
        }
        root.addView(header, LinearLayout.LayoutParams(-1, -2))
        val choices = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(8, 8, 8, 4)
        }
        choices.addView(makeButton("بله") { openMessenger("https://web.bale.ai/") }, LinearLayout.LayoutParams(0, 48, 1f))
        choices.addView(makeButton("شاد") { openMessenger("https://web.shad.ir/") }, LinearLayout.LayoutParams(0, 48, 1f))
        root.addView(choices)
        status = TextView(this).apply {
            text = "برای شروع، پیام‌رسان را انتخاب کن."
            textSize = 13f
            setTextColor(Color.DKGRAY)
            setPadding(12, 8, 12, 8)
        }
        root.addView(status)
        webView = WebView(this)
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.settings.databaseEnabled = true
        webView.settings.loadsImagesAutomatically = true
        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true)
        webView.webChromeClient = WebChromeClient()
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                status.text = "صفحه باز شد؛ برای بررسی مقدماتی، مربع «م» را بزن."
                injectReportPanel()
            }
        }
        root.addView(webView, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun makeButton(label: String, action: () -> Unit): Button =
        Button(this).apply {
            text = label
            isAllCaps = false
            setOnClickListener { action() }
        }

    private fun openMessenger(url: String) {
        status.text = "در حال باز کردن پیام‌رسان..."
        webView.visibility = View.VISIBLE
        webView.loadUrl(url)
    }

    private fun injectReportPanel() {
        val script = """
            (function(){
              document.getElementById('mn-app-launcher')?.remove();
              document.getElementById('mn-report-panel')?.remove();
              const b=document.createElement('button'); b.type='button';
              b.id='mn-app-launcher'; b.textContent='م';
              b.setAttribute('aria-label','باز کردن مقدم نگار');
              b.style.cssText='position:fixed;top:12px;left:12px;z-index:2147483647;width:48px;height:48px;border:2px solid #d8fff0;border-radius:16px;background:linear-gradient(145deg,#00a86b,#00533f);color:#fff;font-size:23px;font-weight:bold;box-shadow:0 3px 12px #555';
              const p=document.createElement('div');
              p.id='mn-report-panel';
              p.style.cssText='display:none;position:fixed;top:68px;left:10px;z-index:2147483647;width:260px;max-height:68vh;overflow:auto;background:#fff;color:#173b30;border:1px solid #9bcdb8;border-radius:14px;padding:13px;direction:rtl;font:14px Tahoma;box-shadow:0 4px 18px #555';
              function scan(){
                const nodes=[...document.querySelectorAll('time,[title],[aria-label]')];
                const values=[];
                const re=/(?:^|\s)(?:[01]?\d|2[0-3]):[0-5]\d(?:\s|$)/;
                for(const e of nodes){
                  if(!e.getClientRects().length) continue;
                  const v=((e.getAttribute('datetime')||'')+' '+(e.getAttribute('title')||'')+' '+(e.getAttribute('aria-label')||'')+' '+(e.innerText||'')).trim();
                  const m=v.match(re);
                  if(m) values.push(m[0].trim());
                }
                const unique=[...new Set(values)];
                const title=(document.querySelector('header h1,header h2,[role="heading"]')?.innerText||document.title||'صفحه باز').trim().slice(0,80).replace(/[&<>"]/g,'');
                const now=new Date().toLocaleDateString('fa-IR');
                p.innerHTML='<div style="font-size:18px;font-weight:bold;color:#00694b">مقدم‌نگار ۰٫۹</div><hr><div>پیام‌رسان: '+(location.hostname.includes('bale')?'بله':location.hostname.includes('shad')?'شاد':'نامشخص')+'</div><p>عنوان صفحه: '+title+'</p><p>نشانه‌های ساعتِ قابل مشاهده: <b>'+unique.length+'</b></p><p>تاریخ امروز: '+now+'</p><p style="font-size:12px;color:#996000;background:#fff7e6;padding:8px;border-radius:8px">این عدد فعلاً شمارش نشانه‌های زمانی صفحه است، نه تعداد قطعی پیام‌ها یا گزارش تأییدشده فعالیت گروه.</p><button id="mn-app-refresh" style="padding:8px 12px;border:0;border-radius:8px;background:#087b55;color:white">بررسی دوباره</button>';
                p.querySelector('#mn-app-refresh').addEventListener('click',function(ev){ev.preventDefault();ev.stopPropagation();scan();});
              }
              b.onclick=()=>{p.style.display=p.style.display==='none'?'block':'none';scan();};
              document.body.appendChild(b); document.body.appendChild(p);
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
