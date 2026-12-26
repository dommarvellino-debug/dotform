package com.dotform.widget

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.core.content.ContextCompat
import org.json.JSONObject

class ConfigActivity : Activity() {

    private lateinit var webView: WebView
    private var widgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    private var waitingForLocation = false

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        widgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            setResult(RESULT_CANCELED, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
        }

        webView = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = true
            settings.allowFileAccessFromFileURLs = true
            addJavascriptInterface(DotformBridge(), "DotformBridge")
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    injectPhoneSetup()
                }
            }
        }
        setContentView(webView)
        webView.loadUrl("file:///android_asset/studio/index.html")
    }

    private fun injectPhoneSetup() {
        val city = WidgetPrefs.loadDesign(this).city.replace("\"", "\\\"")
        val js = """
            (function () {
              if (document.getElementById('phone-setup')) return;
              var card = document.createElement('div');
              card.id = 'phone-setup';
              card.style.cssText = 'padding:14px 0;border-bottom:1px solid #dcddd7;display:flex;flex-direction:column;gap:9px';
              card.innerHTML =
                '<div class="control-title"><h3>Location</h3><span>For real weather</span></div>' +
                '<div style="display:flex;gap:8px">' +
                '<input id="city-input" type="text" placeholder="City, e.g. London" value="$city" ' +
                'style="flex:1;border:1px solid #dcddd7;background:#f7f7f4;padding:9px 10px;font:11px Manrope,sans-serif;color:#151614;outline:none" />' +
                '<button id="city-save" style="border:0;background:#191b18;color:#f7f7f2;padding:0 13px;font:600 11px Manrope,sans-serif;cursor:pointer">Set</button>' +
                '</div>' +
                '<button id="use-location" style="border:1px solid #dcddd7;background:none;color:#555751;padding:8px;font:10px DM Mono,monospace;cursor:pointer">USE PHONE LOCATION</button>' +
                '<span id="setup-status" style="font:9px DM Mono,monospace;color:#777871"></span>';
              var target = document.querySelector('.add-button');
              target.parentNode.insertBefore(card, target);
              document.getElementById('city-save').addEventListener('click', function () {
                var value = document.getElementById('city-input').value;
                document.getElementById('setup-status').textContent = 'Looking up weather…';
                var ok = DotformBridge.setCity(value);
                document.getElementById('setup-status').textContent = ok
                  ? 'Weather updated for ' + value : 'Could not find that city';
              });
              document.getElementById('use-location').addEventListener('click', function () {
                DotformBridge.useMyLocation();
              });
              var note = document.querySelector('.device-note');
              if (note) note.innerHTML = '<span>i</span> Saved to your Dotform Android widget.';
              var toast = document.getElementById('toast');
              if (toast) toast.textContent = 'Widget design saved to your phone';
            })();
        """.trimIndent()
        webView.evaluateJavascript(js, null)
    }

    private fun applyDesign(json: String) {
        val design = WidgetDesign.fromJson(json).copy(city = WidgetPrefs.loadDesign(this).city)
        WidgetPrefs.saveDesign(this, design)
        DotformWidgetReceiver.updateAll(this)
    }

    private fun finishConfiguration() {
        if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
            Toast.makeText(this, "Widget added — check your home screen", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "Design saved — add the Dotform widget from your home screen", Toast.LENGTH_LONG).show()
        }
        finish()
    }

    private fun useLocation() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
            != PackageManager.PERMISSION_GRANTED
        ) {
            waitingForLocation = true
            requestPermissions(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION), 42)
            return
        }
        readLastLocation()
    }

    @SuppressLint("MissingPermission")
    private fun readLastLocation() {
        val manager = getSystemService(LOCATION_SERVICE) as LocationManager
        val loc = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER, LocationManager.PASSIVE_PROVIDER)
            .mapNotNull { runCatching { manager.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.time }
        if (loc == null) {
            Toast.makeText(this, "No saved location yet — enter a city instead", Toast.LENGTH_LONG).show()
            return
        }
        DotformWidgetReceiver.refreshWeatherFor(this, loc.latitude, loc.longitude)
        webView.evaluateJavascript(
            "document.getElementById('setup-status') && (document.getElementById('setup-status').textContent = 'Weather updated from location')",
            null
        )
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 42 && waitingForLocation) {
            waitingForLocation = false
            if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) readLastLocation()
            else Toast.makeText(this, "Location denied — enter a city instead", Toast.LENGTH_SHORT).show()
        }
        if (requestCode == 43) DotformWidgetReceiver.updateAll(this)
    }

    private inner class DotformBridge {
        @JavascriptInterface
        fun save(designJson: String, finish: Boolean) {
            applyDesign(designJson)
            if (finish) runOnUiThread { finishConfiguration() }
        }

        @JavascriptInterface
        fun setupJson(): String {
            val weather = WidgetPrefs.loadWeather(this@ConfigActivity)
            return JSONObject().apply {
                put("city", WidgetPrefs.loadDesign(this@ConfigActivity).city)
                put("weather", weather?.let { "${it.tempC}° ${it.label}" } ?: "")
            }.toString()
        }

        @JavascriptInterface
        fun setCity(city: String): Boolean =
            DotformWidgetReceiver.refreshWeatherForCity(this@ConfigActivity, city)

        @JavascriptInterface
        fun addWidget() {
            if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                finishConfiguration()
            } else {
                Toast.makeText(this@ConfigActivity, "No widget pending — long-press your home screen → Widgets → Dotform to add it", Toast.LENGTH_LONG).show()
            }
        }

        @JavascriptInterface
        fun useMyLocation() {
            runOnUiThread { this@ConfigActivity.useLocation() }
        }

        @JavascriptInterface
        fun requestCalendar() {
            runOnUiThread {
                if (ContextCompat.checkSelfPermission(
                        this@ConfigActivity,
                        Manifest.permission.READ_CALENDAR
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    requestPermissions(arrayOf(Manifest.permission.READ_CALENDAR), 43)
                }
            }
        }
    }
}
