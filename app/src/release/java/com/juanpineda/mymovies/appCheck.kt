package com.juanpineda.mymovies

import android.app.Application
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory

/**
 * App Check en builds de produccion.
 *
 * Play Integrity atestigua que la peticion viene de una instalacion legitima de
 * la app firmada por Play. Sin un token valido, el backend de Firebase AI Logic
 * rechaza la llamada antes de consumir presupuesto del proyecto
 * (REQUIREMENTS.md, "Seguridad de la infraestructura de IA").
 *
 * La variante de depuracion de este mismo archivo usa el proveedor de debug.
 */
fun Application.initAppCheck() {
    FirebaseApp.initializeApp(this)
    FirebaseAppCheck.getInstance()
        .installAppCheckProviderFactory(PlayIntegrityAppCheckProviderFactory.getInstance())
}
