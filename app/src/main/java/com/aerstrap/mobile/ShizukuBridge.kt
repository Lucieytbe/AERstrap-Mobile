package com.aerstrap.mobile
import rikka.shizuku.Shizuku
object ShizukuBridge{
 fun available():Boolean=try{Shizuku.pingBinder()}catch(e:Exception){false}
 fun permissionGranted():Boolean=try{Shizuku.checkSelfPermission()==android.content.pm.PackageManager.PERMISSION_GRANTED}catch(e:Exception){false}
 fun requestPermission(code:Int=1001){if(available()&&!permissionGranted())Shizuku.requestPermission(code)}
 // Écriture réelle via processus Shizuku: nécessite UserService AIDL, voir docs/ARCHITECTURE.md
 // Ne jamais prétendre appliqué sans retour code 0 du service.
}
