package ir.moghadamnegar.app

import android.annotation.SuppressLint
import android.app.Activity
import android.os.Bundle
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient

class MainActivity : Activity() {

    private lateinit var webView: WebView

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        webView = WebView(this)
        setContentView(webView)

        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.settings.databaseEnabled = true

        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true)

        webView.webChromeClient = WebChromeClient()

        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                injectChecker()
            }
        }

        webView.loadUrl("https://web.shad.ir/")
    }

    private fun injectChecker() {
        val script = """
            (function() {
                if (document.getElementById('moghadam-negar-panel')) return;

                const panel = document.createElement('div');
                panel.id = 'moghadam-negar-panel';
                panel.style.cssText = `
                    position:fixed;
                    top:15px;
                    left:10px;
                    right:auto;
                    z-index:999999;
                    background:#ffffff;
                    color:#222;
                    border:2px solid #16834a;
                    border-radius:12px;
                    padding:12px;
                    direction:rtl;
                    font-size:14px;
                    width:230px;
                    box-shadow:0 3px 12px #777;
                `;

                panel.innerHTML = `
                    <b style="color:#16834a">مقدم‌نگار</b>
                    <div id="mn-status" style="margin-top:8px">در حال بررسی...</div>
                    <div id="mn-date" style="margin-top:5px"></div>
                    <button id="mn-check" style="
                        margin-top:10px;
                        padding:8px 12px;
                        background:#16834a;
                        color:white;
                        border:0;
                        border-radius:7px;
                    ">بررسی مجدد</button>
                `;

                document.body.appendChild(panel);

                function checkActivity() {
                    const text = document.body.innerText || "";
                    const dates = [...text.matchAll(
                        /(?:شنبه|یکشنبه|دوشنبه|سه‌شنبه|چهارشنبه|پنجشنبه|جمعه)?\s*\d{1,2}\s+(?:فروردین|اردیبهشت|خرداد|تیر|مرداد|شهریور|مهر|آبان|آذر|دی|بهمن|اسفند)\s+14\d{2}/g
                    )];

                    const today = new Intl.DateTimeFormat(
                        'fa-IR-u-ca-persian',
                        {day:'numeric', month:'long', year:'numeric'}
                    ).format(new Date());

                    const last = dates.length ? dates[dates.length - 1][0].trim() : '';

                    let status = 'نامشخص';
                    let color = '#777';

                    if (last && last.includes(today.replace(/،/g, ''))) {
                        status = 'فعال امروز';
                        color = '#16834a';
                    } else if (last) {
                        status = 'بدون فعالیت امروز';
                        color = '#c0392b';
                    }

                    document.getElementById('mn-status').innerHTML =
                        '<b style="color:' + color + '">' + status + '</b>';

                    document.getElementById('mn-date').innerText =
                        last ? 'آخرین تاریخ قابل مشاهده: ' + last : 'تاریخی پیدا نشد';
                }

                document.getElementById('mn-check').onclick = checkActivity;
                checkActivity();
            })();
        """.trimIndent()

        webView.evaluateJavascript(script, null)
    }

    @Deprecated("Deprecated in Android")
    override fun onBackPressed() {
        if (webView.canGoBack()) {
            webView.goBack()
        } else {
            super.onBackPressed()
        }
    }
}
