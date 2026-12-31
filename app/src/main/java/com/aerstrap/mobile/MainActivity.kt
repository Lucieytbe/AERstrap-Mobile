package com.aerstrap.mobile
import android.app.Activity
import android.os.Bundle
import android.widget.*
import java.io.File
class MainActivity:Activity(){
 private lateinit var editor:EditText; private lateinit var log:TextView
 override fun onCreate(s:Bundle?){super.onCreate(s)
  val root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(32,32,32,32)}
  root.addView(TextView(this).apply{text="AERstrap Mobile";textSize=28f})
  root.addView(TextView(this).apply{text="Roblox FastFlags sans root, Shizuku requis pour appliquer"})
  editor=EditText(this).apply{minLines=10;setText(FastFlags.toJson(FastFlags.presets["Stable 60 A21s"]!!))}
  FastFlags.presets.forEach{entry-> val name=entry.key; val flags=entry.value;root.addView(Button(this).apply{text=name;setOnClickListener{editor.setText(FastFlags.toJson(flags));log.text="Preset chargé: $name"}})}
  root.addView(editor)
  root.addView(Button(this).apply{text="Vérifier compatibilité";setOnClickListener{try{log.text=FastFlags.check(FastFlags.parse(editor.text.toString())).joinToString("\n")}catch(e:Exception){log.text="JSON invalide: ${e.message}"}}})
  root.addView(Button(this).apply{text="Sauvegarder profil";setOnClickListener{File(filesDir,"profile.json").writeText(editor.text.toString());log.text="Profil sauvegardé localement"}})
  root.addView(Button(this).apply{text="Exporter ClientAppSettings.json";setOnClickListener{val f=File(getExternalFilesDir(null),"ClientAppSettings.json");f.writeText(editor.text.toString());log.text="Exporté: ${f.absolutePath}"}})
  root.addView(Button(this).apply{text="Demander Shizuku";setOnClickListener{log.text=if(ShizukuBridge.available()){ShizukuBridge.requestPermission();"Shizuku détecté, permission demandée"}else "Shizuku non démarré: installe Shizuku, débogage sans fil, démarre-le"}})
  log=TextView(this);root.addView(log);setContentView(ScrollView(this).apply{addView(root)})}
}
