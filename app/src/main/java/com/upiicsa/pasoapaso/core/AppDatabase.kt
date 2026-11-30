package com.upiicsa.pasoapaso.core

import android.content.Context
import android.util.Log
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.upiicsa.pasoapaso.ayuda.LineaAyudaDao
import com.upiicsa.pasoapaso.ayuda.LineaAyudaEntity
import com.upiicsa.pasoapaso.diario.DetonanteEntity
import com.upiicsa.pasoapaso.diario.NotaDao
import com.upiicsa.pasoapaso.diario.NotaEmocionalEntity
import com.upiicsa.pasoapaso.emergencia.ContactoDao
import com.upiicsa.pasoapaso.emergencia.ContactoEntity
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

@Database(
    entities = [
        DetonanteEntity::class,
        NotaEmocionalEntity::class,
        ContactoEntity::class,
        LineaAyudaEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun notaDao(): NotaDao
    abstract fun contactoDao(): ContactoDao
    abstract fun lineaAyudaDao(): LineaAyudaDao

    companion object {
        private const val TAG = "AppDatabase"
        private const val DB_NAME = "paso_a_paso_encrypted.db"

        /**
         * Fecha en que se verificaron los teléfonos contra las fuentes oficiales
         * (Secretaría de Salud y CONASAMA). Es una constante y no System.currentTimeMillis()
         * porque el campo significa "cuándo comprobamos que este número sigue vivo",
         * no "cuándo abrió la app por última vez".
         */
        private const val FECHA_VERIFICACION = 1795996800000L // 2026-11-30

        @Volatile
        private var INSTANCE: AppDatabase? = null

        /**
         * Alcance propio para la precarga, con SupervisorJob y manejador de errores.
         *
         * Antes la precarga salía de un CoroutineScope suelto creado al vuelo: una excepción
         * ahí no tenía quién la atrapara y se iba al manejador global, o sea que un fallo
         * precargando dos teléfonos podía tirar la app entera.
         */
        private val alcancePrecarga = CoroutineScope(
            SupervisorJob() + Dispatchers.IO + CoroutineExceptionHandler { _, error ->
                Log.e(TAG, "No se pudo precargar el contenido base de la base de datos", error)
            }
        )

        /**
         * Abre la base de datos cifrada con SQLCipher usando la contraseña maestra
         * liberada por DatabaseKeyProvider (huella o código).
         */
        fun obtenerInstancia(context: Context, passphraseBytes: ByteArray): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: construirBaseDeDatos(context.applicationContext, passphraseBytes).also {
                    INSTANCE = it
                    // Se lanza con INSTANCE ya asignado: antes la precarga vivía en el
                    // Callback.onCreate de Room y leía INSTANCE cuando todavía podía ser nulo
                    alcancePrecarga.launch { precargarSiHaceFalta(it) }
                }
            }
        }

        private fun construirBaseDeDatos(
            appContext: Context,
            passphraseBytes: ByteArray
        ): AppDatabase {
            // Carga nativa de SQLCipher requerida por sqlcipher-android 4.9.x
            System.loadLibrary("sqlcipher")

            val factory = SupportOpenHelperFactory(passphraseBytes)

            return Room.databaseBuilder(
                appContext,
                AppDatabase::class.java,
                DB_NAME
            )
                .openHelperFactory(factory)
                .build()
        }

        /**
         * Precarga el contenido base (PO-01, HU-04). Corre en cada arranque, no solo
         * cuando se crea el archivo, por dos razones:
         *
         *  1. Si la precarga falló aquella única vez, antes no había segunda oportunidad
         *     y el usuario se quedaba para siempre con la pestaña de Red de Ayuda vacía.
         *     En una app cuyo propósito es dar teléfonos de ayuda, ese es el peor fallo.
         *  2. Cuando se agregue una línea nueva en una versión futura, los usuarios que ya
         *     tenían la base creada también la reciben.
         *
         * Es idempotente: las líneas entran por upsert contra un id fijo, y los detonantes
         * solo se insertan si todavía no hay ninguno del sistema. Esa guarda hace falta
         * porque DetonanteEntity genera su id automáticamente, así que insertarlos otra
         * vez no chocaría con nada: crearía cinco duplicados.
         */
        private suspend fun precargarSiHaceFalta(db: AppDatabase) {
            // 1. Detonantes del sistema (Sección 7.3)
            val yaHayDetonantesDelSistema = db.notaDao()
                .observarDetonantes()
                .first()
                .any { it.esDelSistema }

            if (!yaHayDetonantesDelSistema) {
                db.notaDao().insertarDetonantes(
                    listOf(
                        DetonanteEntity(etiqueta = "Escuela", esDelSistema = true),
                        DetonanteEntity(etiqueta = "Familia", esDelSistema = true),
                        DetonanteEntity(etiqueta = "Estrés", esDelSistema = true),
                        DetonanteEntity(etiqueta = "Soledad", esDelSistema = true),
                        DetonanteEntity(etiqueta = "Ganas de consumir", esDelSistema = true)
                    )
                )
            }

            // 2. Líneas oficiales precargadas en el APK (HU-04, PO-01).
            //    Upsert contra un id fijo: repetirlo no duplica, y actualiza el dato si cambió.
            val lineasBase = listOf(
                LineaAyudaEntity(
                    id = "01_emergencias_911",
                    nombre = "Emergencias 911",
                    institucion = "Sistema Nacional de Atención de Llamadas de Emergencia",
                    telefono = "911",
                    horario = "24 horas, 365 días",
                    region = "MX",
                    verificadaEn = FECHA_VERIFICACION
                ),
                LineaAyudaEntity(
                    id = "02_linea_de_la_vida",
                    nombre = "Línea de la Vida",
                    institucion = "CONASAMA · Secretaría de Salud",
                    telefono = "8009112000",
                    horario = "Gratuita, confidencial · 24 horas, 365 días",
                    region = "MX",
                    verificadaEn = FECHA_VERIFICACION
                )
            )
            db.lineaAyudaDao().upsertTodas(lineasBase)
        }

        fun cerrarInstancia() {
            // Si quedaba una precarga a medias, se cancela antes de cerrar: de otro modo
            // intentaría escribir en una base ya cerrada
            alcancePrecarga.coroutineContext.cancelChildren()
            INSTANCE?.close()
            INSTANCE = null
        }
    }
}