package com.olproducciones.musica;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.os.Build;
import android.os.Handler;
import android.os.PowerManager;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.*;
import android.graphics.drawable.GradientDrawable;
import android.content.ClipboardManager;
import android.content.ClipData;
import android.speech.tts.TextToSpeech;
import android.view.accessibility.AccessibilityManager;
import org.json.*;
import java.io.*;
import java.net.*;
import java.util.*;

public class MainActivity extends Activity {
  // Jamendo: pendiente. Requiere clave de API gratuita (client_id); sin clave no se usa.
  static final String JAMENDO_CLIENT_ID = "";
  MediaPlayer mp; boolean prepared = false; String nowPlaying = "";
  TextView status, nowView; SeekBar seek; LinearLayout content, root;
  Handler h = new Handler(); SharedPreferences prefs;
  int tab = 0; static final int PICK = 11;
  boolean highContrast; int themeIdx = 0; ScrollView sv;
  static final String[] TNAMES = {"Azul noche", "Claro", "Alto contraste negro y amarillo", "Atardecer oscuro", "Bosque oscuro"};
  static final int[][] TBG = {{0xFF0D1B3E, 0xFF1A3A6B}, {0xFFFFFFFF, 0xFFE3F2FD}, {0xFF000000, 0xFF000000}, {0xFF3E1F47, 0xFF7B2D26}, {0xFF0B2E1F, 0xFF1B5E3A}};
  static final int[] TTEXT = {0xFFFFFFFF, 0xFF111111, 0xFFFFEB3B, 0xFFFFFFFF, 0xFFFFFFFF};
  void applyTheme() {
    GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, TBG[themeIdx]);
    sv.setBackground(g); colorize(root);
  }
  void colorize(View v) {
    if (v instanceof TextView) {
      boolean isBtn = (v instanceof Button) && !(v instanceof CheckBox);
      if (!isBtn) { ((TextView) v).setTextColor(TTEXT[themeIdx]); ((TextView) v).setHintTextColor(themeIdx == 1 ? 0xFF555555 : 0xFFCCCCCC); }
    }
    if (v instanceof ViewGroup) { ViewGroup vg = (ViewGroup) v; for (int i = 0; i < vg.getChildCount(); i++) colorize(vg.getChildAt(i)); }
  }

  Runnable ticker = new Runnable() { public void run() {
    if (mp != null && prepared && seek != null && !seeking) { try { seek.setMax(Math.max(1, mp.getDuration())); seek.setProgress(mp.getCurrentPosition()); } catch (Exception e) {} }
    h.postDelayed(this, 500); } };
  boolean seeking = false;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    prefs = getSharedPreferences("ol", 0);
    themeIdx = prefs.getInt("theme", 0);
    sv = new ScrollView(this); sv.setFillViewport(true);
    root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setPadding(24, 24, 24, 24);
    sv.addView(root); setContentView(sv);
    TextView title = new TextView(this); title.setText("OL Producciones descargador y reproductor musical"); title.setTextSize(24);
    title.setAccessibilityHeading(true); root.addView(title);
    status = new TextView(this); status.setText("Listo."); status.setTextSize(18);
    status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE); root.addView(status);
    LinearLayout tabs = new LinearLayout(this); tabs.setOrientation(LinearLayout.VERTICAL);
    Button tb = btn("Fondo: " + TNAMES[themeIdx] + ". Toca para cambiar", 0xFF455A64, null);
    tb.setOnClickListener(v -> { themeIdx = (themeIdx + 1) % TNAMES.length; prefs.edit().putInt("theme", themeIdx).apply();
      tb.setText("Fondo: " + TNAMES[themeIdx] + ". Toca para cambiar"); applyTheme(); say("Fondo cambiado a " + TNAMES[themeIdx]); });
    tabs.addView(tb);
    Button rb = btn("Reflexión al abrir: " + (prefs.getBoolean("refl", true) ? "activada" : "apagada") + ". Toca para cambiar", 0xFF455A64, null);
    rb.setOnClickListener(v -> { boolean on = !prefs.getBoolean("refl", true); prefs.edit().putBoolean("refl", on).apply();
      rb.setText("Reflexión al abrir: " + (on ? "activada" : "apagada") + ". Toca para cambiar"); say(on ? "Reflexión al abrir activada. Se oirá la próxima vez que abras la app." : "Reflexión al abrir apagada."); });
    tabs.addView(rb);
    tabs.addView(btn("Descargar música libre", 0xFF2E7D32, v -> show(1)));
    tabs.addView(btn("Emisoras de radio", 0xFF6A1B9A, v -> show(2)));
    tabs.addView(btn("Reproductor", 0xFF1565C0, v -> show(0)));
    root.addView(tabs);
    content = new LinearLayout(this); content.setOrientation(LinearLayout.VERTICAL); root.addView(content);
    root.setFocusableInTouchMode(true); root.requestFocus();
    show(1); h.post(ticker);
    if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 5);
    welcome();
  }

  static final String WELCOME = "Bienvenido al descargador y reproductor musical de OL Producciones, donde puedes escuchar y descargar música, reproducir música y escuchar enlaces de radio.";
  static final String[] REFL = {
    "Cada día es una página en blanco; escribe algo amable.",
    "La música no pide permiso para llegar al corazón.",
    "Escuchar con atención es una forma de querer.",
    "Lo pequeño, repetido con cariño, se vuelve grande.",
    "Hoy puedes ser la voz que alguien necesitaba oír.",
    "El silencio también es parte de la canción.",
    "Sembrar paciencia hoy da paz mañana.",
    "Una palabra buena viaja más lejos que una antena.",
    "No tienes que verlo todo para avanzar con rumbo.",
    "La constancia suena mejor que la prisa.",
    "Compartir lo que sabes multiplica lo que tienes.",
    "Cada error enseña algo que ningún acierto muestra.",
    "Ayudar sin ruido es de las mejores músicas.",
    "La calma se practica, como un instrumento.",
    "Hoy es buen día para agradecer algo pequeño.",
    "Quien escucha con respeto construye puentes.",
    "La alegría compartida crece, como las ondas de una radio.",
    "Un paso firme vale más que cien promesas.",
    "Habla con claridad y escucha con paciencia.",
    "Lo que haces con amor deja eco.",
    "El esfuerzo de hoy es la tranquilidad de mañana.",
    "No compares tu camino; cada voz tiene su tono.",
    "Una sonrisa se oye aunque no se vea.",
    "Aprender es una forma de rejuvenecer.",
    "Cuida tus palabras; son semillas.",
    "La esperanza también se transmite en onda.",
    "Haz tu parte y deja que el resto fluya.",
    "Los buenos amigos son como las buenas canciones: se quedan.",
    "Respira hondo; el mundo no se acaba en este minuto.",
    "La generosidad no tiene volumen, pero se nota.",
    "Hoy puedes empezar de nuevo, sin pedir permiso.",
    "Lo importante muchas veces se dice bajito.",
    "Una mente curiosa nunca está sola.",
    "Dar las gracias abre más puertas que exigir.",
    "La disciplina es el ritmo de los sueños.",
    "Cada mañana trae una frecuencia nueva para sintonizar.",
    "Quien comparte alegría, la recibe de vuelta.",
    "Escucha lo que te hace bien y regálalo.",
    "Un buen día se construye con pequeñas decisiones.",
    "Tu voz importa; úsala para sumar."};
  TextToSpeech tts;
  void welcome() {
    String full = WELCOME;
    TextView w = new TextView(this); w.setText(WELCOME); w.setTextSize(18); w.setPadding(0, 12, 0, 12);
    root.addView(w, 2);
    if (prefs.getBoolean("refl", true)) {
      String r = REFL[new Random().nextInt(REFL.length)];
      TextView rv = new TextView(this); rv.setText("Reflexión: " + r); rv.setTextSize(18); rv.setPadding(0, 6, 0, 12); root.addView(rv, 3);
      full = WELCOME + " Reflexión: " + r;
    }
    applyTheme();
    final String say = full;
    AccessibilityManager am = (AccessibilityManager) getSystemService(ACCESSIBILITY_SERVICE);
    if (am != null && am.isEnabled() && am.isTouchExplorationEnabled()) { status.setText(say); status.announceForAccessibility(say); }
    else { tts = new TextToSpeech(this, st -> { if (st == TextToSpeech.SUCCESS) { tts.setLanguage(new Locale("es")); tts.speak(say, TextToSpeech.QUEUE_FLUSH, null, "w"); } }); }
  }

  Button btn(String t, int color, View.OnClickListener l) {
    Button b = new Button(this); b.setText(t); b.setTextSize(20); b.setAllCaps(false);
    b.setTextColor(Color.WHITE); b.setBackgroundColor(color); b.setMinHeight(150); b.setOnClickListener(l);
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2); p.topMargin = 12; b.setLayoutParams(p); return b;
  }
  void pasteBtns(EditText e, String what) {
    content.addView(btn("Pegar " + what, 0xFF455A64, v -> {
      ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
      if (cm != null && cm.hasPrimaryClip() && cm.getPrimaryClip().getItemCount() > 0 && cm.getPrimaryClip().getItemAt(0).getText() != null) {
        e.setText(cm.getPrimaryClip().getItemAt(0).getText().toString().trim()); e.setSelection(e.getText().length()); say("Pegado en el campo: " + what); }
      else say("No hay nada copiado para pegar."); }));
    content.addView(btn("Copiar " + what, 0xFF37474F, v -> {
      ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
      if (e.getText().length() == 0) { say("El campo está vacío."); return; }
      cm.setPrimaryClip(ClipData.newPlainText("enlace", e.getText().toString())); say("Copiado."); }));
  }
  static final String[][] PRESET = {
    {"Región Latina", "http://jcbroadcast.org:8000/regionlatina"},
    {"Onda Digital FM Guadalajara, España", "https://radio.serviciosderadio.com/listen/onda_digital_fm_guadalajara/radio.mp3"},
    {"Multy Radios: La Más Querida", "https://streamtotal.net/proxy/querida/stream"},
    {"Multy Radios: Quiteña Stereo", "https://streamtotal.net/proxy/wilson/stream"},
    {"Multy Radios: La Voz de Crucita", "https://stream2.mcvhost.com/lavozdecrucita"},
    {"Multy Radios: Radio Malchingui", "https://one.cloudstreaming.eu/proxy/radiomalchingui/stream"},
    {"Multy Radios: Radio Cristo del Consuelo", "https://stream.zeno.fm/qxhr822pq7zuv"},
    {"Multy Radios: Vanidad Plus", "https://one.cloudstreaming.eu/proxy/vanidadfm/stream"},
    {"Ecuador: Radio Paz y Bien 104.5 FM Ambato", "https://s7.myradiostream.com/59906/listen.mp3"},
    {"Ecuador: Francisco Estéreo 102.5 FM Quito", "https://sonicpanel.zonaradio.net/8252/stream"},
    {"Ecuador: Radio Canela Quito 106.5", "https://canelaradio.makrodigital.com/stream/canelaradioquito"},
    {"Ecuador: Radio Pichincha", "https://icecast.radiopichincha.com/radiopichincha"},
    {"Ecuador: HCJB La Voz de los Andes 89.3", "https://streamingecuador.net:8287/hcjb"},
    {"Ecuador: Los 40 Ecuador", "https://streamingecuador.com:7051/stream"},
    {"Ecuador: La Otra 91.3", "https://laotrafm.makrodigital.com/stream/laotrafmquito"},
    {"Ecuador: Onda Positiva 94.1", "https://streamingecuador.net:8011/radioondapositiva"},
    {"Ecuador: Forever Radio 92.5", "https://streamingecuador.net:8014/forever"},
    {"Ecuador: Antena Uno 90.5", "https://dattavolt.com/8202/stream"},
    {"Puerto Rico: NotiUno 630 AM", "https://server10.servistreaming.com/proxy/notiuno/stream"},
    {"Puerto Rico: La X 100.7 FM", "https://stream.eleden.com/lax.aac/lax.aac.stream/playlist.m3u8"},
    {"Puerto Rico: Fidelity 95.7 FM", "https://server7.servistreaming.com/proxy/fidelity?mp=%2Fstream%3Ftype%3D.mp3&_=1"},
    {"Onda Digital FM Costa Rica", "https://radio.serviciosderadio.com/listen/onda_digital_fm_costa_rica/radio.aac"},
    {"Onda Digital FM Nacional (España)", "https://radio.serviciosderadio.com/listen/onda_digital_fm/radio.mp3"},
    {"Radio María Quito (señal de Ecuador)", "http://dreamsiteradiocp4.com:8010/stream"},
    {"Radio María Cuenca (Ecuador)", "http://radioserver11.profesionalhosting.com:9069/stream"},
    {"Radio Santa María 1490 AM Azogues (Ecuador)", "http://192.95.16.140:8020/stream"},
    {"Radio Tuya (Cali, Colombia)", "https://radiotuya.net/envivo/"},
    {"Radio Atómica (Armenia, Colombia)", "https://radioatomica.net/live/"},
    {"Radio María Colombia", "http://dreamsiteradiocp.com:8076/"},
    {"Radio María Perú", "http://dreamsiteradiocp4.com:8020/"},
    {"Radio María Chile", "http://dreamsiteradiocp.com:8066/stream"},
    {"Radio María Bolivia", "http://dreamsiteradiocp4.com:8022/stream"},
    {"Radio María Panamá", "https://dreamsiteradiocp2.com/proxy/rmpanama2?mp=/stream"},
    {"Radio María Costa Rica 100.7", "http://dreamsiteradiocp2.com:8044/stream"},
    {"Radio María El Salvador 107.3", "http://dreamsiteradiocp.com:8098/stream"},
    {"Radio María España", "https://dreamsiteradiocp4.com/proxy/rmspain1?mp=/stream/1/"},
    {"Radio Santa María (Chile)", "https://archi-us.digitalproserver.com/santa-maria-am.aac"},
    {"Radio Santa María (República Dominicana)", "https://paginas.moisespaulino.com/proxy/rsantamaria/stream?type=.mp3"},
    {"Límite FM Guadalajara (España)", "https://radio.serviciosderadio.com/listen/limite_fm_guadalajara/radio.mp3"},
    {"Límite FM Nacional (España)", "https://radio.serviciosderadio.com/listen/limite_fm/radio.mp3"},
    {"Argentina: Mitre AM 790", "https://playerservices.streamtheworld.com/api/livestream-redirect/AM790_56AAC.aac"},
    {"Argentina: Rock and Pop 95.9", "https://playerservices.streamtheworld.com/api/livestream-redirect/ROCKANDPOPAAC.aac"},
    {"Perú: Radio Exitosa", "https://neptuno-2-audio.mediaserver.digital/79525baf-b0f5-4013-a8bd-3c5c293c6561"},
    {"Perú: Radio Panamericana", "https://mdstrm.com/audio/6598b62dded1380470f4e539/icecast.audio"},
    {"Perú: La Noventera", "https://host.gometri.com/proxy/lanoventera/stream/"},
    {"Venezuela: Éxitos 90.5 FM Puerto Ordaz", "https://acp4.lorini.net:10109/stream"},
    {"Venezuela: Radio La Romántica", "https://stream.zeno.fm/28hgnyp8568uv"},
    {"Colombia: Caracol Radio Bogotá", "https://playerservices.streamtheworld.com/api/livestream-redirect/CARACOL_RADIOAAC.aac"},
    {"Colombia: Blu Radio", "http://26513.live.streamtheworld.com:3690/BLURADIO_SC"},
    {"México: Rock en español (ACIR)", "https://18193.live.streamtheworld.com:443/ACIR20_S01AAC.aac"},
    {"España: Cadena 100", "http://cadena100-streamers-mp3.flumotion.com/cope/cadena100.mp3"},
    {"España: esRadio Madrid", "http://livestreaming3.esradio.fm/stream64.mp3"},
    {"Argentina: La 100 Buenos Aires", "https://playerservices.streamtheworld.com/api/livestream-redirect/FM999_56.mp3"},
    {"Estados Unidos: 101 Smooth Jazz", "http://jking.cdnstream1.com/b22139_128mp3"},
    {"Estados Unidos: Classic Vinyl HD", "https://icecast.walmradio.com:8443/classic"}};
  TextView heading(String t) { TextView v = new TextView(this); v.setText(t); v.setTextSize(22); v.setAccessibilityHeading(true); v.setPadding(0, 30, 0, 6); return v; }
  EditText field(String hint, String desc) { EditText e = new EditText(this); e.setHint(hint); e.setContentDescription(desc); e.setTextSize(18); e.setSingleLine(true); return e; }
  void say(String s) { status.setText(s); status.announceForAccessibility(s); }
  void ui(Runnable r) { runOnUiThread(r); }

  void show(int t) {
    tab = t; seek = null; content.removeAllViews();
    if (t == 0) playerTab(); else if (t == 1) downloadTab(); else radioTab();
    root.requestFocus();
    applyTheme();
    String[] names = {"Reproductor", "Descargar música libre", "Emisoras de radio"};
    say("Sección " + names[t]);
  }

  // ---------- Reproductor ----------
  void playerTab() {
    content.addView(heading("Reproductor"));
    nowView = new TextView(this); nowView.setTextSize(18); nowView.setText(nowPlaying.isEmpty() ? "Nada cargado." : "Cargado: " + nowPlaying);
    content.addView(nowView);
    content.addView(btn("Reproducir", 0xFF2E7D32, v -> { if (mp != null && prepared) { mp.start(); say("Reproduciendo"); } else say("No hay nada cargado. Abre un audio, una descarga o una emisora."); }));
    content.addView(btn("Pausar", 0xFFBF360C, v -> { if (mp != null && prepared && mp.isPlaying()) { mp.pause(); say("Pausa en " + mp.getCurrentPosition() / 1000 + " segundos"); } else say("No se está reproduciendo nada"); }));
    content.addView(btn("Detener y volver al inicio", 0xFFC62828, v -> { if (mp != null && prepared) { mp.pause(); mp.seekTo(0); say("Detenido, al inicio"); } else say("No hay nada cargado"); }));
    content.addView(btn("Abrir un audio del teléfono", 0xFF1565C0, v -> {
      Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT); i.addCategory(Intent.CATEGORY_OPENABLE); i.setType("audio/*");
      i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
      String last = prefs.getString("lastUri", "");
      if (Build.VERSION.SDK_INT >= 26 && !last.isEmpty()) { try { i.putExtra("android.provider.extra.INITIAL_URI", Uri.parse(last)); } catch (Exception e) {} }
      say("Se abre el selector de archivos. Busca el audio y tócalo."); startActivityForResult(i, PICK); }));
    if (!prefs.getString("lastUri", "").isEmpty()) content.addView(btn("Reproducir el último audio abierto: " + prefs.getString("lastName", "audio"), 0xFF00695C, v -> playUri(prefs.getString("lastUri", ""), prefs.getString("lastName", "audio"), true)));
    seek = new SeekBar(this); seek.setContentDescription("Posición del audio");
    seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
      public void onProgressChanged(SeekBar s, int p, boolean user) { if (user && mp != null && prepared) mp.seekTo(p); }
      public void onStartTrackingTouch(SeekBar s) { seeking = true; }
      public void onStopTrackingTouch(SeekBar s) { seeking = false; if (mp != null && prepared) mp.seekTo(s.getProgress()); } });
    seek.setAccessibilityDelegate(new View.AccessibilityDelegate() {
      public void onInitializeAccessibilityNodeInfo(View v, AccessibilityNodeInfo info) { super.onInitializeAccessibilityNodeInfo(v, info); info.setStateDescription(timeText()); } });
    content.addView(seek);
    LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.VERTICAL);
    row.addView(btn("Atrás 10 segundos", 0xFF455A64, v -> jump(-10000)));
    row.addView(btn("Adelante 10 segundos", 0xFF455A64, v -> jump(10000)));
    row.addView(btn("Atrás 1 segundo", 0xFF37474F, v -> jump(-1000)));
    row.addView(btn("Adelante 1 segundo", 0xFF37474F, v -> jump(1000)));
    row.addView(btn("¿En qué segundo voy?", 0xFF37474F, v -> say(timeText())));
    content.addView(row);
    content.addView(heading("Enlace de streaming"));
    EditText su = field("Enlace de streaming (http o https)", "Enlace de streaming"); su.setInputType(InputType.TYPE_TEXT_VARIATION_URI); content.addView(su); pasteBtns(su, "enlace de streaming");
    EditText sn = field("Nombre para guardarla (opcional)", "Nombre para guardar la emisora"); content.addView(sn);
    content.addView(btn("Reproducir este enlace ahora", 0xFF2E7D32, v -> {
      String x = su.getText().toString().trim();
      if (!x.startsWith("http")) { say("Escribe o pega un enlace que empiece con http o https."); return; }
      playUri(x, sn.getText().length() > 0 ? sn.getText().toString() : "enlace de streaming", false); }));
    content.addView(btn("Guardar como emisora", 0xFF6A1B9A, v -> {
      String x = su.getText().toString().trim();
      if (!x.startsWith("http")) { say("Escribe o pega un enlace que empiece con http o https."); return; }
      String nm = sn.getText().toString().trim(); if (nm.isEmpty()) { String hst = Uri.parse(x).getHost(); nm = hst == null ? "Emisora" : hst; }
      try { JSONArray a = new JSONArray(prefs.getString("radios", "[]")); a.put(new JSONObject().put("n", nm).put("u", x)); prefs.edit().putString("radios", a.toString()).apply(); } catch (Exception e) {}
      say("Guardada como emisora: " + nm + ". Está en Emisoras de radio, en Mis emisoras."); }));
    content.addView(heading("Mis descargas"));
    File[] fs = musicDir().listFiles();
    if (fs == null || fs.length == 0) { TextView t = new TextView(this); t.setText("Aún no hay descargas."); t.setTextSize(18); content.addView(t); }
    else { Arrays.sort(fs); for (File f : fs) { final File ff = f; content.addView(btn("Escuchar: " + f.getName(), 0xFF00695C, v -> playUri(Uri.fromFile(ff).toString(), ff.getName(), true))); } }
  }
  String timeText() { if (mp == null || !prepared) return "Sin audio"; try { return "Segundo " + mp.getCurrentPosition() / 1000 + " de " + mp.getDuration() / 1000; } catch (Exception e) { return "Sin audio"; } }
  void jump(int ms) { if (mp == null || !prepared) { say("No hay nada cargado"); return; } int p = Math.max(0, Math.min(mp.getDuration(), mp.getCurrentPosition() + ms)); mp.seekTo(p); say(timeText().replace(" de ", " de ")); }
  File musicDir() { File d = getExternalFilesDir(android.os.Environment.DIRECTORY_MUSIC); if (d == null) d = new File(getFilesDir(), "music"); d.mkdirs(); return d; }

  @Override protected void onActivityResult(int rq, int rc, Intent data) {
    if (rq == PICK && rc == RESULT_OK && data != null && data.getData() != null) {
      Uri u = data.getData(); String name = u.getLastPathSegment(); if (name == null) name = "audio"; else if (name.contains("/")) name = name.substring(name.lastIndexOf('/') + 1);
      try { getContentResolver().takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION); } catch (Exception e) {}
      prefs.edit().putString("lastUri", u.toString()).putString("lastName", name).apply();
      playUri(u.toString(), name, true);
    }
  }

  void playUri(String uri, String name, boolean local) {
    try { if (mp != null) { mp.release(); } } catch (Exception e) {}
    prepared = false; nowPlaying = name; mp = new MediaPlayer();
    try { Intent si = new Intent(this, KeepAliveService.class); if (Build.VERSION.SDK_INT >= 26) startForegroundService(si); else startService(si); } catch (Exception e) {}
    mp.setWakeMode(this, PowerManager.PARTIAL_WAKE_LOCK);
    say((local ? "Cargando " : "Conectando con la emisora ") + name + "…");
    try {
      mp.setDataSource(this, Uri.parse(uri));
      mp.setOnPreparedListener(m -> { prepared = true; m.start(); say("Reproduciendo " + name); if (nowView != null) nowView.setText("Cargado: " + name); });
      mp.setOnErrorListener((m, w, e) -> { prepared = false; say("No se pudo reproducir " + name + ". Revisa el enlace o tu conexión."); return true; });
      mp.setOnCompletionListener(m -> say("Terminó " + name));
      mp.prepareAsync();
    } catch (Exception e) { say("No se pudo abrir " + name + ": " + e.getMessage()); }
  }

  // ---------- Descargar ----------
  LinearLayout results;
  void downloadTab() {
    content.addView(heading("Descargar música libre"));
    TextView info = new TextView(this); info.setTextSize(16);
    info.setText("Busca en Internet Archive música con licencia libre y descárgala. Solo descarga lo que tengas permiso de usar. Esta app no baja música de YouTube ni Spotify.");
    content.addView(info);
    content.addView(btn("Biblioteca de audio de YouTube (gratis y legal)", 0xFFB71C1C, v -> {
      try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/audiolibrary"))); say("Abriendo la biblioteca de audio de YouTube en el navegador."); }
      catch (Exception e) { say("No se pudo abrir el navegador."); } }));
    TextView yt = new TextView(this); yt.setTextSize(16);
    yt.setText("Cómo bajar música de la biblioteca de audio de YouTube: 1. Toca el botón de arriba; se abre el navegador. 2. Entra con tu cuenta de Google. 3. En la pestaña Música, filtra por género, ánimo o duración. 4. Toca Descargar junto a la pista para guardar el MP3. 5. Vuelve aquí, ve a Reproductor y usa Abrir un audio del teléfono. Algunas pistas piden dar crédito al autor; revisa la licencia de cada una. Esta biblioteca está pensada para videos de YouTube; en un teléfono puede que debas usar la versión de escritorio del navegador.");
    content.addView(yt);
    EditText q = field("Artista, título o género", "Texto de búsqueda"); content.addView(q);
    results = new LinearLayout(this); results.setOrientation(LinearLayout.VERTICAL);
    content.addView(btn("Buscar música libre", 0xFF2E7D32, v -> search(q.getText().toString().trim())));
    content.addView(results);
    content.addView(heading("Descargar de un enlace directo"));
    EditText u = field("Enlace directo a un archivo de audio (https://…mp3)", "Enlace directo al archivo de audio"); u.setInputType(InputType.TYPE_TEXT_VARIATION_URI); content.addView(u); pasteBtns(u, "enlace de descarga");
    CheckBox cb = new CheckBox(this); cb.setText("Confirmo que tengo permiso para usar este archivo"); cb.setTextSize(16); content.addView(cb);
    content.addView(btn("Descargar de este enlace", 0xFF1565C0, v -> {
      String s = u.getText().toString().trim();
      if (!cb.isChecked()) { say("Marca primero la casilla de permiso."); return; }
      if (!s.startsWith("http")) { say("Escribe un enlace que empiece con http o https."); return; }
      String n = Uri.parse(s).getLastPathSegment(); if (n == null || n.isEmpty()) n = "audio_" + System.currentTimeMillis() + ".mp3";
      download(s, n); }));
  }

  void search(String q) {
    if (q.isEmpty()) { say("Escribe qué quieres buscar."); return; }
    say("Buscando " + q + "…"); results.removeAllViews();
    new Thread(() -> {
      try {
        String query = "(" + q + ") AND mediatype:audio AND (licenseurl:*creativecommons* OR licenseurl:*publicdomain*)";
        String url = "https://archive.org/advancedsearch.php?q=" + URLEncoder.encode(query, "UTF-8") + "&fl%5B%5D=identifier&fl%5B%5D=title&rows=15&output=json";
        JSONArray docs = new JSONObject(get(url)).getJSONObject("response").getJSONArray("docs");
        ui(() -> {
          if (docs.length() == 0) { say("No encontré resultados para " + q); return; }
          say("Encontré " + docs.length() + " resultados. Están debajo del botón Buscar.");
          for (int i = 0; i < docs.length(); i++) { JSONObject d = docs.optJSONObject(i); if (d == null) continue;
            final String id = d.optString("identifier"); String t = d.optString("title", id);
            results.addView(btn("Descargar: " + t, 0xFF00695C, v -> downloadItem(id, t))); }
        });
      } catch (Exception e) { ui(() -> say("Falló la búsqueda: " + e.getMessage())); }
    }).start();
  }

  void downloadItem(String id, String title) {
    say("Preparando " + title + "…");
    new Thread(() -> {
      try {
        JSONArray files = new JSONObject(get("https://archive.org/metadata/" + id)).getJSONArray("files");
        String pick = null;
        for (int i = 0; i < files.length(); i++) { String n = files.getJSONObject(i).optString("name"); if (n.toLowerCase().endsWith(".mp3")) { pick = n; break; } }
        if (pick == null) for (int i = 0; i < files.length(); i++) { String n = files.getJSONObject(i).optString("name"); if (n.toLowerCase().matches(".*\\.(ogg|flac|wav|m4a)$")) { pick = n; break; } }
        if (pick == null) { ui(() -> say("Ese elemento no tiene un archivo de audio descargable.")); return; }
        final String f = pick;
        ui(() -> download("https://archive.org/download/" + id + "/" + Uri.encode(f, "/"), id + "_" + f.replace('/', '_')));
      } catch (Exception e) { ui(() -> say("No se pudo preparar la descarga: " + e.getMessage())); }
    }).start();
  }

  void download(String url, String fname) {
    say("Descargando " + fname + "…");
    new Thread(() -> {
      try {
        HttpURLConnection c = open(url); int total = c.getContentLength();
        File out = new File(musicDir(), fname.replaceAll("[\\\\/:*?\"<>|]", "_"));
        try (InputStream in = c.getInputStream(); FileOutputStream os = new FileOutputStream(out)) {
          byte[] buf = new byte[32768]; int n; long done = 0; int lastQ = 0;
          while ((n = in.read(buf)) > 0) { os.write(buf, 0, n); done += n;
            if (total > 0) { int pc = (int) (done * 100 / total) / 25; if (pc > lastQ && pc < 4) { lastQ = pc; final int p = pc * 25; ui(() -> say("Descarga al " + p + " por ciento")); } } }
        }
        ui(() -> { say("Descarga terminada: " + out.getName() + ". Está en el Reproductor, en Mis descargas."); });
      } catch (Exception e) { ui(() -> say("Falló la descarga: " + e.getMessage())); }
    }).start();
  }

  HttpURLConnection open(String url) throws Exception {
    for (int i = 0; i < 6; i++) {
      HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection(); c.setConnectTimeout(15000); c.setReadTimeout(30000); c.setInstanceFollowRedirects(false);
      c.setRequestProperty("User-Agent", "OLProduccionesMusica/0.1");
      int code = c.getResponseCode();
      if (code >= 300 && code < 400) { url = new URL(new URL(url), c.getHeaderField("Location")).toString(); continue; }
      if (code != 200) throw new IOException("Servidor respondió " + code);
      return c;
    }
    throw new IOException("Demasiadas redirecciones");
  }
  String get(String url) throws Exception {
    try (BufferedReader r = new BufferedReader(new InputStreamReader(open(url).getInputStream(), "UTF-8"))) { StringBuilder sb = new StringBuilder(); String l; while ((l = r.readLine()) != null) sb.append(l); return sb.toString(); }
  }

  // ---------- Radio ----------
  void radioTab() {
    content.addView(heading("Emisoras de radio"));
    EditText n = field("Nombre de la emisora", "Nombre de la emisora"); content.addView(n);
    EditText u = field("Enlace del stream (http o https)", "Enlace del stream de la emisora"); u.setInputType(InputType.TYPE_TEXT_VARIATION_URI); content.addView(u); pasteBtns(u, "enlace de emisora");
    content.addView(btn("Agregar emisora", 0xFF6A1B9A, v -> {
      String name = n.getText().toString().trim(), url = u.getText().toString().trim();
      if (name.isEmpty() || !url.startsWith("http")) { say("Escribe un nombre y un enlace que empiece con http o https."); return; }
      try { JSONArray a = new JSONArray(prefs.getString("radios", "[]")); a.put(new JSONObject().put("n", name).put("u", url)); prefs.edit().putString("radios", a.toString()).apply(); } catch (Exception e) {}
      say("Emisora agregada: " + name); show(2); }));
    content.addView(heading("Emisoras incluidas"));
    for (String[] r : PRESET) { final String[] rr = r; content.addView(btn("Escuchar " + r[0], 0xFF4527A0, v -> playUri(rr[1], rr[0], false))); }
    content.addView(heading("Mis emisoras"));
    try {
      JSONArray a = new JSONArray(prefs.getString("radios", "[]"));
      if (a.length() == 0) { TextView t = new TextView(this); t.setText("Aún no hay emisoras."); t.setTextSize(18); content.addView(t); }
      for (int i = 0; i < a.length(); i++) { final int idx = i; final String name = a.getJSONObject(i).getString("n"), url = a.getJSONObject(i).getString("u");
        content.addView(btn("Escuchar " + name, 0xFF4527A0, v -> playUri(url, name, false)));
        content.addView(btn("Quitar " + name, 0xFF757575, v -> { try { JSONArray b = new JSONArray(); for (int j = 0; j < a.length(); j++) if (j != idx) b.put(a.get(j)); prefs.edit().putString("radios", b.toString()).apply(); } catch (Exception e) {} say("Quitada " + name); show(2); })); }
    } catch (Exception e) {}
    TextView note = new TextView(this); note.setTextSize(16); note.setText("Para parar o pausar la emisora usa los botones de la sección Reproductor."); content.addView(note);
  }

  @Override protected void onDestroy() { super.onDestroy(); h.removeCallbacks(ticker); if (isFinishing()) { stopService(new Intent(this, KeepAliveService.class)); if (mp != null) mp.release(); if (tts != null) tts.shutdown(); } }
}
