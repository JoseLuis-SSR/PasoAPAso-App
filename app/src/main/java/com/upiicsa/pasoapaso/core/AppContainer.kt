package com.upiicsa.pasoapaso.core

import android.content.Context
import com.upiicsa.pasoapaso.asistente.ContencionChatEngine
import com.upiicsa.pasoapaso.asistente.MotorChatAsistente
import com.upiicsa.pasoapaso.asistente.MotorChatLocal
import com.upiicsa.pasoapaso.ayuda.AyudaRepository
import com.upiicsa.pasoapaso.diario.DiarioRepository
import com.upiicsa.pasoapaso.diario.PatronesAnalyzer
import com.upiicsa.pasoapaso.emergencia.ContactoRepository
import com.upiicsa.pasoapaso.seguridad.DatabaseKeyProvider
import com.upiicsa.pasoapaso.seguridad.PreferenciasSeguras

class AppContainer(
    context: Context,
    passphrase: ByteArray,
    // Se recibe el mismo proveedor que creó MainActivity, no uno nuevo: es el que
    // guarda la contraseña de la base en memoria mientras dura la sesión. Ajustes lo
    // necesita para poder envolverla con el Keystore al activar la huella.
    val databaseKeyProvider: DatabaseKeyProvider
) {
    private val appContext = context.applicationContext

    val preferenciasSeguras: PreferenciasSeguras = PreferenciasSeguras(appContext)

    val database: AppDatabase = AppDatabase.obtenerInstancia(
        context = appContext,
        passphraseBytes = passphrase
    )

    val diarioRepository: DiarioRepository = DiarioRepository(database.notaDao())
    val contactoRepository: ContactoRepository = ContactoRepository(database.contactoDao())
    val ayudaRepository: AyudaRepository = AyudaRepository(database.lineaAyudaDao())
    val patronesAnalyzer: PatronesAnalyzer = PatronesAnalyzer(database.notaDao())

    val motorChatAsistente: MotorChatAsistente = ContencionChatEngine(MotorChatLocal())
}