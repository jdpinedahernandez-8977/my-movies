package com.juanpineda.mymovies

import android.app.Application
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

/**
 * App Check en builds de depuracion.
 *
 * Play Integrity exige una firma de Play Store, asi que en emulador y en
 * dispositivos de desarrollo se usa el proveedor de depuracion. En el primer
 * arranque el SDK imprime en Logcat una linea
 * "Enter this debug secret into the allow list...": ese token hay que darlo de
 * alta en Firebase Console -> App Check -> la app Android -> Gestionar tokens
 * de depuracion. Es por instalacion: al reinstalar la app cambia.
 *
 * Esta funcion existe por duplicado, una version por variante, para que el
 * proveedor de depuracion no viaje nunca en el APK de release (la dependencia
 * es `debugImplementation`).
 */
fun Application.initAppCheck() {
    FirebaseApp.initializeApp(this)
    FirebaseAppCheck.getInstance()
        .installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
}
