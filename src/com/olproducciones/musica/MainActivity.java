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
  MediaPlayer mp; boolean prepared = false; String nowPlaying = "";
  TextView status, nowView; LinearLayout content, root;
  Handler h = new Handler(); SharedPreferences prefs;
  int themeIdx = 0; ScrollView sv;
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


  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    prefs = getSharedPreferences("ol", 0);
    themeIdx = prefs.getInt("theme", 0);
    sv = new ScrollView(this); sv.setFillViewport(true);
    root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setPadding(24, 24, 24, 24);
    sv.addView(root); setContentView(sv);
    TextView title = new TextView(this); title.setText("ol producciones aplicación para escuchar radio en Android"); title.setTextSize(24);
    title.setAccessibilityHeading(true); root.addView(title);
    TextView credit = new TextView(this); credit.setText("creado por Osvaldo Luis Ortiz Martínez"); credit.setTextSize(16); root.addView(credit);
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
    root.addView(tabs);
    content = new LinearLayout(this); content.setOrientation(LinearLayout.VERTICAL); root.addView(content);
    root.setFocusableInTouchMode(true); root.requestFocus();
    show(0);
    if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 5);
    welcome();
  }

  static final String WELCOME = "Bienvenido a ol producciones aplicación para escuchar radio en Android, creado por Osvaldo Luis Ortiz Martínez. Escucha y sintoniza tus emisoras favoritas. Si tienes una radio que no se escucha en las aplicaciones, escribe su nombre y pega su enlace en los cuadros de abajo, y se queda guardada en tu aplicación.";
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
    {"Radiocentro Estéreo Digital (Villahermosa, Tabasco, México)", "https://stream.zeno.fm/z3h4kaa6n98uv"},
    {"Radio Panamericana Ecuador", "https://dattavolt.com/8226/stream"},
    {"Puerto Rico AM: NotiUno 630", "http://68.235.35.243:9027/;stream.mp3"},
    {"Puerto Rico AM: WKAQ 580", "https://televicentro.streamguys1.com/wkaqam/playlist.m3u8"},
    {"Puerto Rico AM: WAPA Radio 680", "https://livestreamcdn.net:2000/stream/waparadio"},
    {"Puerto Rico AM: Radio Paz 810 (WKVM)", "https://streams.proftsc.com/listen/wkvm/wkvm.mp3"},
    {"Puerto Rico AM: WPAB 550 Ponce", "http://68.235.35.243:9059/stream"},
    {"Puerto Rico AM: Radio Coamo 1450 (WCPR)", "https://coamomal.radioca.st/stream/1/"},
    {"Puerto Rico AM: Radio Isla 1320", "https://server7.servistreaming.com/proxy/radioisla?mp=/stream?type=.mp3&_=1"},
    {"Puerto Rico FM: La X 100.7", "https://stream.eleden.com:8230/lax.aac"},
    {"Puerto Rico FM: La Mega 106.9", "https://liveaudio.lamusica.com/PR_WMEG_icy"},
    {"Puerto Rico FM: Z93 Zeta 93", "https://liveaudio.lamusica.com/PR_WZNT_icy"},
    {"Puerto Rico: Católica Radio", "https://live.turadio.stream:7017/catolicaradiopr"},
    {"Venezuela FM: Onda La Superestación 107.9", "https://acp4.lorini.net:2060/stream"},
    {"Venezuela FM: Candela Pura 91.9", "https://acp2.lorini.net:58400/stream"},
    {"ESPN Deportes Radio 1460 AM (afiliada de Las Vegas, EE. UU.)", "https://playerservices.streamtheworld.com/api/livestream-redirect/KENOAMAAC.aac"},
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
    content.removeAllViews();
    radioTab();
    root.requestFocus();
    applyTheme();
    
  }

  android.media.audiofx.Equalizer fxEq; android.media.audiofx.BassBoost fxBass; android.media.audiofx.LoudnessEnhancer fxLoud; String fxErr = "";
  static final String[] FXN = {"Normal", "Voz clara", "Más graves", "Más agudos y brillo", "Más volumen"};
  void releaseFx() { try { if (fxEq != null) fxEq.release(); } catch (Exception e) {} try { if (fxBass != null) fxBass.release(); } catch (Exception e) {} try { if (fxLoud != null) fxLoud.release(); } catch (Exception e) {} fxEq = null; fxBass = null; fxLoud = null; }
  void attachFx() {
    releaseFx(); fxErr = ""; int m = prefs.getInt("fx", 0); if (mp == null || m == 0) return;
    int sid = mp.getAudioSessionId();
    try {
      if (m == 4) { fxLoud = new android.media.audiofx.LoudnessEnhancer(sid); fxLoud.setTargetGain(900); fxLoud.setEnabled(true); return; }
      fxEq = new android.media.audiofx.Equalizer(0, sid); short n = fxEq.getNumberOfBands(); short lo = fxEq.getBandLevelRange()[0], hi = fxEq.getBandLevelRange()[1];
      for (short i = 0; i < n; i++) { int hz = fxEq.getCenterFreq(i) / 1000; double f = 0;
        if (m == 1) f = hz < 150 ? -0.4 : hz < 500 ? -0.1 : hz < 5000 ? 0.6 : 0.2;
        else if (m == 2) f = hz < 250 ? 0.7 : hz < 1000 ? 0.3 : 0;
        else if (m == 3) f = hz < 500 ? -0.1 : hz < 3000 ? 0.2 : 0.7;
        int lv = (int) (f > 0 ? f * hi : (-f) * lo); fxEq.setBandLevel(i, (short) Math.max(lo, Math.min(hi, lv))); }
      fxEq.setEnabled(true);
      if (m == 2) { fxBass = new android.media.audiofx.BassBoost(0, sid); if (fxBass.getStrengthSupported()) fxBass.setStrength((short) 700); fxBass.setEnabled(true); }
    } catch (Throwable e) { fxErr = "Este teléfono no permite ese efecto de sonido."; }
  }
  void playUri(String uri, String name, boolean local) {
    try { if (mp != null) { mp.release(); } } catch (Exception e) {}
    prepared = false; nowPlaying = name; mp = new MediaPlayer(); attachFx(); if (!fxErr.isEmpty()) say(fxErr);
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

  // ---------- Radio ----------
  void radioTab() {
    content.addView(heading("Emisoras de radio"));
    content.addView(btn("Radio: pausar o seguir", 0xFFEF6C00, v -> { try { if (mp != null && prepared) { if (mp.isPlaying()) { mp.pause(); say("Radio en pausa."); } else { mp.start(); say("Siguiendo la radio."); } } else say("No hay ninguna emisora cargada. Toca Escuchar en una emisora."); } catch (Exception e) { say("No hay ninguna emisora cargada."); } }));
    content.addView(btn("Radio: detener", 0xFFC62828, v -> { try { if (mp != null) { mp.release(); mp = null; prepared = false; say("Radio detenida."); } else say("No hay ninguna emisora sonando."); } catch (Exception e) { say("No hay ninguna emisora sonando."); } try { stopService(new Intent(this, KeepAliveService.class)); } catch (Exception e) {} }));
    Button fxb = btn("Sonido: " + FXN[Math.min(prefs.getInt("fx", 0), FXN.length - 1)] + ". Toca para cambiar", 0xFF4527A0, null);
    fxb.setOnClickListener(v -> { int nx = (prefs.getInt("fx", 0) + 1) % FXN.length; prefs.edit().putInt("fx", nx).apply(); fxb.setText("Sonido: " + FXN[nx] + ". Toca para cambiar"); attachFx(); say(fxErr.isEmpty() ? "Sonido " + FXN[nx] + "." + (mp != null && prepared ? "" : " Se aplica cuando escuches una emisora.") : fxErr); });
    content.addView(fxb);
    EditText n = field("Nombre de la emisora", "Nombre de la emisora"); content.addView(n);
    EditText u = field("Enlace del stream (http o https)", "Enlace del stream de la emisora"); u.setInputType(InputType.TYPE_TEXT_VARIATION_URI); content.addView(u); pasteBtns(u, "enlace de emisora");
    content.addView(btn("Agregar emisora", 0xFF6A1B9A, v -> {
      String name = n.getText().toString().trim(), url = u.getText().toString().trim();
      if (name.isEmpty() || !url.startsWith("http")) { say("Escribe un nombre y un enlace que empiece con http o https."); return; }
      try { JSONArray a = new JSONArray(prefs.getString("radios", "[]")); a.put(new JSONObject().put("n", name).put("u", url)); prefs.edit().putString("radios", a.toString()).apply(); } catch (Exception e) {}
      say("Emisora agregada: " + name); show(2); }));
    content.addView(heading("Contáctanos"));
    TextView inv = new TextView(this); inv.setTextSize(18);
    inv.setText("¿Quieres que tu radio se escuche en esta aplicación? Envíanos el enlace de tu radio por WhatsApp y la agregamos en la próxima actualización.\nWhatsApp: +593 96 322 7048\nWhatsApp: +593 99 991 1210 (Ana Lucía)");
    inv.setContentDescription("¿Quieres que tu radio se escuche en esta aplicación? Envíanos el enlace de tu radio por WhatsApp y la agregamos en la próxima actualización. WhatsApp: más cinco nueve tres, nueve seis, tres dos dos, siete cero cuatro ocho. WhatsApp: más cinco nueve tres, nueve nueve, nueve nueve uno, uno dos uno cero, Ana Lucía.");
    inv.setTextIsSelectable(true); inv.setPadding(0, 0, 0, 12); content.addView(inv);
    content.addView(btn("Escribir por WhatsApp al +593 96 322 7048", 0xFF1B5E20, v -> {
      try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/593963227048"))); say("Abriendo WhatsApp."); }
      catch (Exception e) { say("No se pudo abrir WhatsApp. Escribe al número 593 96 322 7048."); } }));
    content.addView(btn("Escribir por WhatsApp a Ana Lucía al +593 99 991 1210", 0xFF1B5E20, v -> {
      try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/593999911210"))); say("Abriendo WhatsApp."); }
      catch (Exception e) { say("No se pudo abrir WhatsApp. Escribe al número 593 99 991 1210."); } }));
    content.addView(heading("Emisoras incluidas"));
    final java.text.Collator col = java.text.Collator.getInstance(new Locale("es")); col.setStrength(java.text.Collator.PRIMARY);
    String[][] sorted = PRESET.clone(); Arrays.sort(sorted, (a, b) -> col.compare(a[0].substring(a[0].indexOf(": ") + 2 > 1 && a[0].indexOf(": ") < 30 ? a[0].indexOf(": ") + 2 : 0), b[0].substring(b[0].indexOf(": ") + 2 > 1 && b[0].indexOf(": ") < 30 ? b[0].indexOf(": ") + 2 : 0)));
    for (String[] r : sorted) { final String[] rr = r; content.addView(btn("Escuchar " + r[0], 0xFF4527A0, v -> playUri(rr[1], rr[0], false))); }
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

  @Override protected void onDestroy() { super.onDestroy(); if (isFinishing()) { stopService(new Intent(this, KeepAliveService.class)); if (mp != null) mp.release(); if (tts != null) tts.shutdown(); } }
}
