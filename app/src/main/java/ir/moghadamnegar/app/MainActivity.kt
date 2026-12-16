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
    private lateinit var root: LinearLayout
    private lateinit var webView: WebView
    private lateinit var status: TextView

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun buildScreen() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(246, 248, 250))
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        val header = TextView(this).apply {
            text = "مقدم‌نگار"
            textSize = 22f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(20, 105, 75))
            gravity = Gravity.CENTER
            setPadding(12, 16, 12, 16)
        }
        root.addView(header, LinearLayout.LayoutParams(-1, -2))

        val choices = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(8, 8, 8, 4)
        }
        choices.addView(makeButton("بله") { openMessenger("https://web.bale.ai/") },
            LinearLayout.LayoutParams(0, 48, 1f))
        choices.addView(makeButton("شاد") { openMessenger("https://web.shad.ir/") },
            LinearLayout.LayoutParams(0, 48, 1f))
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
                status.text = "صفحه باز شد؛ برای گزارش، مربع «م» داخل صفحه را بزن."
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
              if(document.getElementById('mn-app-launcher')) return;
              const b=document.createElement('button');
              b.id='mn-app-launcher'; b.textContent='م';
              b.style.cssText='position:fixed;top:12px;left:12px;z-index:2147483647;width:46px;height:46px;border:0;border-radius:12px;background:#14694b;color:#fff;font-size:22px;font-weight:bold;box-shadow:0 2px 8px #777';
              const p=document.createElement('div');
              p.style.cssText='display:none;position:fixed;top:66px;left:10px;z-index:2147483647;width:250px;max-height:65vh;overflow:auto;background:#fff;color:#222;border:1px solid #bbb;border-radius:12px;padding:12px;direction:rtl;font:14px Tahoma;box-shadow:0 3px 14px #777';
              function scan(){
                const nodes=[...document.querySelectorAll('time,[title],[aria-label]')];
                const values=[];
                for(const e of nodes){
                  const v=((e.getAttribute('datetime')||'')+' '+(e.getAttribute('title')||'')+' '+(e.getAttribute('aria-label')||'')+' '+(e.innerText||'')).trim();
                  if(/(?:^|\s)(?:[01]?\d|2[0-3]):[0-5]\d(?:\s|$)/.test(v)) values.push(v.slice(0,100));
                }
                const unique=[...new Set(values)];
                const now=new Date().toLocaleDateString('fa-IR');
                p.innerHTML='<b>مقدم‌نگار</b><hr><div>پیام‌رسان: '+(location.hostname.includes('bale')?'بله':location.hostname.includes('shad')?'شاد':'سایت دیگر')+'</div><p>نشانه‌های زمان قابل مشاهده: '+unique.length+'</p><p>تاریخ امروز: '+now+'</p><p style="color:#a65b00">این نسخه آزمایشی است؛ شمارش پیام‌ها و فعالیت امروز هنوز از ساختار سایت تأیید نشده است.</p><button id="mn-app-refresh">بررسی دوباره</button>';
                p.querySelector('#mn-app-refresh').onclick=scan;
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
