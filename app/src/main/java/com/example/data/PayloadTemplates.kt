package com.example.data

data class PayloadTemplateEntry(
  val id: String,
  val name: String,
  val category: String,
  val summary: String,
  val template: String,
)

object PayloadTemplates {
  private const val MOBILE_CHROME_UA =
    "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/148.0.0.0 Mobile Safari/537.36"

  private const val FB_APP_UA =
    "Mozilla/5.0 (Linux; Android 14; SM-S166V Build/UP1A.231005.007; wv) AppleWebKit/537.36 (KHTML, like Gecko) Version/4.0 Chrome/131.0.6778.200 Mobile Safari/537.36 [FB_IAB/FB4A;FBAV/510.0.0.48.94;]"

  val quickChips: List<PayloadTemplateEntry> = listOf(
    PayloadTemplateEntry(
      id = "quick_connect",
      name = "CONNECT",
      category = "Basic",
      summary = "Classic CONNECT front.",
      template = "[method] [host_port] [protocol][crlf]Host: [host][crlf]Connection: Keep-Alive[crlf][crlf]",
    ),
    PayloadTemplateEntry(
      id = "quick_connect_ua",
      name = "CONNECT + UA",
      category = "Basic",
      summary = "[ua] = current mobile Chrome (see Apps & browsers).",
      template = "[method] [host_port] [protocol][crlf]Host: [host][crlf]User-Agent: [ua][crlf]Connection: Keep-Alive[crlf][crlf]",
    ),
    PayloadTemplateEntry(
      id = "quick_get",
      name = "GET",
      category = "Basic",
      summary = "Plain GET front.",
      template = "GET / [protocol][crlf]Host: [host][crlf]Connection: Keep-Alive[crlf][crlf]",
    ),
    PayloadTemplateEntry(
      id = "quick_split_host",
      name = "Split host",
      category = "Inject & split",
      summary = "Delay-split CONNECT with injected Host header.",
      template = "[method] [host_port] [protocol][crlf][delay_split]Host: [host][crlf]X-Online-Host: [host][crlf]Connection: Keep-Alive[crlf][crlf]",
    ),
    PayloadTemplateEntry(
      id = "quick_online_host",
      name = "Online-Host",
      category = "Inject & split",
      summary = "X-Online-Host and X-Forward-Host front injection.",
      template = "[method] [host_port] [protocol][crlf]X-Online-Host: [host][crlf]X-Forward-Host: [host][crlf]User-Agent: [ua][crlf][crlf]",
    ),
    PayloadTemplateEntry(
      id = "quick_websocket",
      name = "WebSocket",
      category = "WebSocket",
      summary = "Plain WebSocket handshake.",
      template = "GET / [protocol][crlf]Host: [host][crlf]Upgrade: websocket[crlf]Connection: Upgrade[crlf][crlf]",
    ),
    PayloadTemplateEntry(
      id = "quick_fb_app",
      name = "Facebook app",
      category = "Facebook",
      summary = "FB4A 510 in-app browser UA (2026 build).",
      template = "[method] [host_port] [protocol][crlf]Host: [host][crlf]User-Agent: $FB_APP_UA[crlf]Connection: Keep-Alive[crlf][crlf]",
    ),
  )

  val all: List<PayloadTemplateEntry> = listOf(
    // Basic
    PayloadTemplateEntry(
      id = "tpl_01",
      name = "CONNECT",
      category = "Basic",
      summary = "Classic CONNECT front.",
      template = "[method] [host_port] [protocol][crlf]Host: [host][crlf]Connection: Keep-Alive[crlf][crlf]",
    ),
    PayloadTemplateEntry(
      id = "tpl_02",
      name = "CONNECT + UA",
      category = "Basic",
      summary = "[ua] = current mobile Chrome (see Apps & browsers).",
      template = "[method] [host_port] [protocol][crlf]Host: [host][crlf]User-Agent: [ua][crlf]Connection: Keep-Alive[crlf][crlf]",
    ),
    PayloadTemplateEntry(
      id = "tpl_03",
      name = "GET",
      category = "Basic",
      summary = "Plain GET front.",
      template = "GET / [protocol][crlf]Host: [host][crlf]Connection: Keep-Alive[crlf][crlf]",
    ),
    PayloadTemplateEntry(
      id = "tpl_04",
      name = "GET + UA",
      category = "Basic",
      summary = "GET front carrying a browser UA.",
      template = "GET / [protocol][crlf]Host: [host][crlf]User-Agent: [ua][crlf]Connection: Keep-Alive[crlf][crlf]",
    ),
    PayloadTemplateEntry(
      id = "tpl_05",
      name = "POST",
      category = "Basic",
      summary = "Empty form POST front.",
      template = "POST / [protocol][crlf]Host: [host][crlf]Content-Type: application/x-www-form-urlencoded[crlf]Content-Length: 0[crlf]Connection: Keep-Alive[crlf][crlf]",
    ),
    PayloadTemplateEntry(
      id = "tpl_06",
      name = "HEAD",
      category = "Basic",
      summary = "Body-less front; some relays tolerate it better.",
      template = "HEAD / [protocol][crlf]Host: [host][crlf]Connection: Keep-Alive[crlf][crlf]",
    ),
    PayloadTemplateEntry(
      id = "tpl_07",
      name = "OPTIONS",
      category = "Basic",
      summary = "CORS-style preflight front.",
      template = "OPTIONS / [protocol][crlf]Host: [host][crlf]Connection: Keep-Alive[crlf][crlf]",
    ),
    PayloadTemplateEntry(
      id = "tpl_08",
      name = "HTTP/2 preface",
      category = "Basic",
      summary = "h2c client preface; some fronting CDNs answer it.",
      template = "PRI * HTTP/2.0[crlf][crlf]SM[crlf][crlf]",
    ),

    // Inject & split
    PayloadTemplateEntry(
      id = "tpl_09",
      name = "Front inject",
      category = "Inject & split",
      summary = "Front GET request before CONNECT after [split].",
      template = "GET / [protocol][crlf]Host: [host][crlf][split][method] [host_port] [protocol][crlf]Host: [host][crlf]Connection: Keep-Alive[crlf][crlf]",
    ),
    PayloadTemplateEntry(
      id = "tpl_10",
      name = "Back inject",
      category = "Inject & split",
      summary = "CONNECT first, then injected GET front.",
      template = "[method] [host_port] [protocol][crlf][split]GET / [protocol][crlf]Host: [host][crlf]Connection: Keep-Alive[crlf][crlf]",
    ),
    PayloadTemplateEntry(
      id = "tpl_11",
      name = "Split",
      category = "Inject & split",
      summary = "Split after the request line.",
      template = "[method] [host_port] [protocol][crlf][split]Host: [host][crlf]Connection: Keep-Alive[crlf][crlf]",
    ),
    PayloadTemplateEntry(
      id = "tpl_12",
      name = "Delay split",
      category = "Inject & split",
      summary = "Pause TCP write before Host header to bypass DPI.",
      template = "[method] [host_port] [protocol][crlf][delay_split]Host: [host][crlf]Connection: Keep-Alive[crlf][crlf]",
    ),
    PayloadTemplateEntry(
      id = "tpl_13",
      name = "Split host",
      category = "Inject & split",
      summary = "Delay-split CONNECT with injected Host header.",
      template = "[method] [host_port] [protocol][crlf][delay_split]Host: [host][crlf]X-Online-Host: [host][crlf]Connection: Keep-Alive[crlf][crlf]",
    ),
    PayloadTemplateEntry(
      id = "tpl_14",
      name = "Instant split",
      category = "Inject & split",
      summary = "Immediate TCP write flush between segments.",
      template = "[method] [host_port] [protocol][crlf][instant_split]Host: [host][crlf]Connection: Keep-Alive[crlf][crlf]",
    ),
    PayloadTemplateEntry(
      id = "tpl_15",
      name = "Direct (no CONNECT)",
      category = "Inject & split",
      summary = "Plain HTTP front without CONNECT framing.",
      template = "GET http://[host]/ [protocol][crlf]Host: [host][crlf]Connection: Keep-Alive[crlf][crlf]",
    ),
    PayloadTemplateEntry(
      id = "tpl_16",
      name = "Host + X-Forward-Host",
      category = "Inject & split",
      summary = "Dual Host + X-Forward-Host forwarding front.",
      template = "[method] [host_port] [protocol][crlf]Host: [host][crlf]X-Online-Host: [host][crlf]X-Forward-Host: [host][crlf]Connection: Keep-Alive[crlf][crlf]",
    ),
    PayloadTemplateEntry(
      id = "tpl_17",
      name = "Online-Host",
      category = "Inject & split",
      summary = "X-Online-Host and X-Forward-Host with browser UA.",
      template = "[method] [host_port] [protocol][crlf]X-Online-Host: [host][crlf]X-Forward-Host: [host][crlf]User-Agent: [ua][crlf][crlf]",
    ),
    PayloadTemplateEntry(
      id = "tpl_18",
      name = "Rotating host",
      category = "Inject & split",
      summary = "Point the URL at a raw host list; one entry per connect.",
      template = "[method] [host_port] [protocol][crlf]Host: [rotate=https://example.com/hosts.txt][crlf][crlf]",
    ),
    PayloadTemplateEntry(
      id = "tpl_19",
      name = "Raw request",
      category = "Inject & split",
      summary = "The engine's own CONNECT bytes, verbatim.",
      template = "[raw]",
    ),
    PayloadTemplateEntry(
      id = "tpl_20",
      name = "Zain KW (space host)",
      category = "Inject & split",
      summary = "Zain Kuwait space-host pattern (as seen in DarkTunnel shares).",
      template = "[method] [host_port]@www.kw.zain.com [protocol][crlf][crlf]POST http://www.kw.zain.com/ [protocol][crlf]Host: www.kw.zain.com[crlf]Connection: Keep-Alive[crlf][crlf]",
    ),

    // WebSocket
    PayloadTemplateEntry(
      id = "tpl_21",
      name = "WebSocket",
      category = "WebSocket",
      summary = "Plain WebSocket handshake.",
      template = "GET / [protocol][crlf]Host: [host][crlf]Upgrade: websocket[crlf]Connection: Upgrade[crlf][crlf]",
    ),
    PayloadTemplateEntry(
      id = "tpl_22",
      name = "WebSocket + UA",
      category = "WebSocket",
      summary = "WebSocket handshake plus a browser UA.",
      template = "GET / [protocol][crlf]Host: [host][crlf]User-Agent: [ua][crlf]Upgrade: websocket[crlf]Connection: Upgrade[crlf][crlf]",
    ),
    PayloadTemplateEntry(
      id = "tpl_23",
      name = "WebSocket (split)",
      category = "WebSocket",
      summary = "Handshake, then the real request at the split point.",
      template = "GET / [protocol][crlf]Host: [host][crlf]Upgrade: websocket[crlf]Connection: Upgrade[crlf][crlf][split]",
    ),
    PayloadTemplateEntry(
      id = "tpl_24",
      name = "RYZE (Telegram WS)",
      category = "WebSocket",
      summary = "Admin-panel [RYZE] sender (Telegram host).",
      template = "HTTP/1.1[crlf]Host: telegram.org[crlf]User-Agent: [ua][crlf]Connection: Upgrade[crlf]Upgrade: websocket[crlf]Sec-WebSocket-Version: 13[crlf][crlf]",
    ),
    PayloadTemplateEntry(
      id = "tpl_25",
      name = "Viber WS (ROBI/AIRTEL)",
      category = "WebSocket",
      summary = "Admin-panel [ROBI] / [AIRTEL] sender (Viber host).",
      template = "HTTP/1.1[crlf]Host: viber.com[crlf]User-Agent: [ua][crlf]Connection: Upgrade[crlf]Upgrade: websocket[crlf]Sec-WebSocket-Version: 13[crlf][crlf]",
    ),

    // Facebook
    PayloadTemplateEntry(
      id = "tpl_26",
      name = "Facebook app",
      category = "Facebook",
      summary = "FB4A 510 in-app browser UA (2026 build).",
      template = "[method] [host_port] [protocol][crlf]Host: [host][crlf]User-Agent: $FB_APP_UA[crlf]Connection: Keep-Alive[crlf][crlf]",
    ),
    PayloadTemplateEntry(
      id = "tpl_27",
      name = "Facebook (FBAN)",
      category = "Facebook",
      summary = "Classic FBAN FB4A app UA (operator tricks often expect it).",
      template = "[method] [host_port] [protocol][crlf]Host: [host][crlf]User-Agent: [FBAN/FB4A;FBAV/333.0.0.30.119;FBBV/313672640;FBDM/{density=3.0,width=1080,height=2176};FBLC/en_US;FBRV/314445779;FBCR/Grameenphone;FBMF/samsung;FBBD/samsung;FBPN/com.facebook.katana;FBDV/SM-G975F;FBSV/11;FBOP/1;FBCA/arm64-v8a:;][crlf]Connection: Keep-Alive[crlf][crlf]",
    ),
    PayloadTemplateEntry(
      id = "tpl_28",
      name = "Messenger",
      category = "Facebook",
      summary = "Messenger (Orca) WebView UA.",
      template = "[method] [host_port] [protocol][crlf]Host: [host][crlf]User-Agent: Mozilla/5.0 (Linux; Android 11; TECNO KE5 Build/RP1A.200720.011; wv) AppleWebKit/537.36 (KHTML, like Gecko) Version/4.0 Chrome/120.0.6099.144 Mobile Safari/537.36 [FBAN/Orca-Android;FBAV/440.0.0.32.109;][crlf]Connection: Keep-Alive[crlf][crlf]",
    ),
    PayloadTemplateEntry(
      id = "tpl_29",
      name = "Internet.org (Free Basics)",
      category = "Facebook",
      summary = "Free Basics style UA; drop or edit the X-IORG-BSID header.",
      template = "[method] [host_port] [protocol][crlf]Host: [host][crlf]User-Agent: [FBAN/InternetOrgApp;FBAV/185.0.0.0.0;][crlf]X-IORG-BSID: 00000000-0000-0000-0000-000000000000[crlf]Connection: Keep-Alive[crlf][crlf]",
    ),
    PayloadTemplateEntry(
      id = "tpl_29b",
      name = "Trojan Proxy (DarkTunnel style)",
      category = "Facebook",
      summary = "CONNECT proxy payload for Trojan TCP SSL/TLS -> Proxy -> Target.",
      template = "CONNECT [host_port] HTTP/1.1[crlf]Host: [host_port][crlf]proxy-connection: keep-alive[crlf]User-Agent: FBAN/InternetOrgApp;FBAV/185.0.0.0.0;][crlf]x-iorg-bsid: @ayaz[crlf][crlf]",
    ),

    // Opera
    PayloadTemplateEntry(
      id = "tpl_30",
      name = "Opera Mini (Presto)",
      category = "Opera",
      summary = "Classic proxy-browser UA (the zero-rating workhorse).",
      template = "[method] [host_port] [protocol][crlf]Host: [host][crlf]User-Agent: Opera/9.80 (Android; Opera Mini/8.0.1807/36.1609; U; en) Presto/2.12.423 Version/12.16[crlf]Connection: Keep-Alive[crlf][crlf]",
    ),
    PayloadTemplateEntry(
      id = "tpl_31",
      name = "Opera Mini (OPR)",
      category = "Opera",
      summary = "Current Opera Mini (Chromium WebView) UA.",
      template = "[method] [host_port] [protocol][crlf]Host: [host][crlf]User-Agent: Mozilla/5.0 (Linux; U; Android 15; CPH2705 Build/AP3A.240905.015.A2) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.6778.200 Mobile Safari/537.36 OPR/86.0.2254.75248[crlf]Connection: Keep-Alive[crlf][crlf]",
    ),
    PayloadTemplateEntry(
      id = "tpl_32",
      name = "Opera (Android)",
      category = "Opera",
      summary = "Opera for Android UA.",
      template = "[method] [host_port] [protocol][crlf]Host: [host][crlf]User-Agent: Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36 OPR/86.0.0.0[crlf]Connection: Keep-Alive[crlf][crlf]",
    ),

    // Apps & browsers
    PayloadTemplateEntry(
      id = "tpl_33",
      name = "Chrome (Android)",
      category = "Apps & browsers",
      summary = "Reduced UA — no device model, Chrome 148. Matches [ua].",
      template = "[method] [host_port] [protocol][crlf]Host: [host][crlf]User-Agent: $MOBILE_CHROME_UA[crlf]Connection: Keep-Alive[crlf][crlf]",
    ),
    PayloadTemplateEntry(
      id = "tpl_34",
      name = "Chrome (Desktop)",
      category = "Apps & browsers",
      summary = "Desktop Chrome for relays that prefer PC-looking traffic.",
      template = "[method] [host_port] [protocol][crlf]Host: [host][crlf]User-Agent: Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/148.0.0.0 Safari/537.36[crlf]Connection: Keep-Alive[crlf][crlf]",
    ),
    PayloadTemplateEntry(
      id = "tpl_35",
      name = "Firefox (Android)",
      category = "Apps & browsers",
      summary = "Firefox for Android UA.",
      template = "[method] [host_port] [protocol][crlf]Host: [host][crlf]User-Agent: Mozilla/5.0 (Android 14; Mobile; rv:132.0) Gecko/132.0 Firefox/132.0[crlf]Connection: Keep-Alive[crlf][crlf]",
    ),
    PayloadTemplateEntry(
      id = "tpl_36",
      name = "UC Browser",
      category = "Apps & browsers",
      summary = "UC Browser UA (popular on BD/ME free-data bundles).",
      template = "[method] [host_port] [protocol][crlf]Host: [host][crlf]User-Agent: Mozilla/5.0 (Linux; U; Android 13; en-US; SM-A225F Build/TP1A.220624.014) AppleWebKit/537.36 (KHTML, like Gecko) Version/4.0 Chrome/100.0.4896.58 UCBrowser/13.4.0.1306 Mobile Safari/537.36[crlf]Connection: Keep-Alive[crlf][crlf]",
    ),
    PayloadTemplateEntry(
      id = "tpl_37",
      name = "YouTube",
      category = "Apps & browsers",
      summary = "YouTube app UA (video-bundle zero-rating).",
      template = "[method] [host_port] [protocol][crlf]Host: [host][crlf]User-Agent: com.google.android.youtube/19.16.39 (Linux; U; Android 14; en_US; SM-S918B) gzip[crlf]Connection: Keep-Alive[crlf][crlf]",
    ),
    PayloadTemplateEntry(
      id = "tpl_38",
      name = "TikTok",
      category = "Apps & browsers",
      summary = "TikTok (musically) app UA.",
      template = "[method] [host_port] [protocol][crlf]Host: [host][crlf]User-Agent: com.zhiliaoapp.musically/2023009040 (Linux; U; Android 13; en_US; SM-A536B) Cronet/TTNetVersion:b4d74d15[crlf]Connection: Keep-Alive[crlf][crlf]",
    ),
    PayloadTemplateEntry(
      id = "tpl_39",
      name = "WhatsApp",
      category = "Apps & browsers",
      summary = "WhatsApp client UA.",
      template = "[method] [host_port] [protocol][crlf]Host: [host][crlf]User-Agent: WhatsApp/2.24.13.79 A[crlf]Connection: Keep-Alive[crlf][crlf]",
    ),
    PayloadTemplateEntry(
      id = "tpl_40",
      name = "Instagram",
      category = "Apps & browsers",
      summary = "Instagram app UA (density/device fields are read by some packs).",
      template = "[method] [host_port] [protocol][crlf]Host: [host][crlf]User-Agent: Instagram 317.0.0.37.109 Android (33/13; 420dpi; 1080x2400; samsung; SM-S911B; dm1q; qcom; en_US; 571834574)[crlf]Connection: Keep-Alive[crlf][crlf]",
    ),
    PayloadTemplateEntry(
      id = "tpl_41",
      name = "Snapchat",
      category = "Apps & browsers",
      summary = "Snapchat app UA.",
      template = "[method] [host_port] [protocol][crlf]Host: [host][crlf]User-Agent: Snapchat/12.85.0.40 (SM-G991B; Android 13#33; gzip)[crlf]Connection: Keep-Alive[crlf][crlf]",
    ),
    PayloadTemplateEntry(
      id = "tpl_42",
      name = "Dalvik (Android VM)",
      category = "Apps & browsers",
      summary = "Stock Android HTTP stack UA (bare app requests).",
      template = "[method] [host_port] [protocol][crlf]Host: [host][crlf]User-Agent: Dalvik/2.1.0 (Linux; U; Android 13; SM-G991B Build/TP1A.220624.014)[crlf]Connection: Keep-Alive[crlf][crlf]",
    ),
    PayloadTemplateEntry(
      id = "tpl_43",
      name = "okhttp",
      category = "Apps & browsers",
      summary = "okhttp library UA.",
      template = "[method] [host_port] [protocol][crlf]Host: [host][crlf]User-Agent: okhttp/4.12.0[crlf]Connection: Keep-Alive[crlf][crlf]",
    ),
    PayloadTemplateEntry(
      id = "tpl_44",
      name = "curl",
      category = "Apps & browsers",
      summary = "curl UA for tool-like traffic.",
      template = "[method] [host_port] [protocol][crlf]Host: [host][crlf]User-Agent: curl/8.7.1[crlf]Connection: Keep-Alive[crlf][crlf]",
    ),
  )
}
