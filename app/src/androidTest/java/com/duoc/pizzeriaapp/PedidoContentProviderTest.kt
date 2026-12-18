package com.duoc.pizzeriaapp

import android.content.ContentUris
import android.content.ContentValues
import android.net.Uri
import android.provider.BaseColumns
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.duoc.pizzeriaapp.providers.PedidoContentProvider
import com.duoc.pizzeriaapp.repositorio.RepositorioProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith

// Verifica la lectura del provider desde el mismo uid de la app (que sí
// tiene el permiso propio). La consulta externa con adb queda fuera porque
// el usuario shell no posee el permiso normal.
@RunWith(AndroidJUnit4::class)
class PedidoContentProviderTest {

    private val contexto = InstrumentationRegistry.getInstrumentation().targetContext
    private val uriPedidos = Uri.parse("content://${PedidoContentProvider.AUTHORITY}/pedidos")

    @Test
    fun consultaTodosLosPedidos() {
        contexto.contentResolver.query(uriPedidos, null, null, null, null)?.use { cursor ->
            assertTrue(cursor.count > 0)
            assertTrue(cursor.getColumnIndex(BaseColumns._ID) >= 0)
            assertTrue(cursor.getColumnIndex("estado") >= 0)
            assertTrue(cursor.getColumnIndex("repartidor") >= 0)
        } ?: throw AssertionError("El provider devolvió null.")
    }

    @Test
    fun consultaPedidoPorId() {
        val primero = RepositorioProvider.pedidos.pedidos.value.first()
        val uri = ContentUris.withAppendedId(uriPedidos, primero.id.toLong())

        contexto.contentResolver.query(
            uri,
            arrayOf(BaseColumns._ID, "estado"),
            null,
            null,
            null
        )?.use { cursor ->
            assertEquals(1, cursor.count)
            assertTrue(cursor.moveToFirst())
            assertEquals(primero.id, cursor.getInt(cursor.getColumnIndexOrThrow(BaseColumns._ID)))
        } ?: throw AssertionError("El provider devolvió null.")
    }

    @Test
    fun rechazaColumnasNoPermitidas() {
        assertConsultaInvalida {
            contexto.contentResolver.query(
                uriPedidos,
                arrayOf(BaseColumns._ID, "columna_invalida"),
                null,
                null,
                null
            )
        }
    }

    @Test
    fun rechazaParametrosDeConsultaNoSoportados() {
        assertConsultaInvalida {
            contexto.contentResolver.query(uriPedidos, null, "estado = ?", arrayOf("ENVIADO"), null)
        }
        assertConsultaInvalida {
            contexto.contentResolver.query(uriPedidos, null, null, arrayOf("x"), null)
        }
        assertConsultaInvalida {
            contexto.contentResolver.query(uriPedidos, null, null, null, "cliente ASC")
        }
    }

    @Test
    fun rechazaOperacionesDeEscritura() {
        val valores = ContentValues().apply { put("estado", "ENVIADO") }

        assertSoloLectura { contexto.contentResolver.insert(uriPedidos, valores) }
        assertSoloLectura { contexto.contentResolver.update(uriPedidos, valores, null, null) }
        assertSoloLectura { contexto.contentResolver.delete(uriPedidos, null, null) }
    }

    // El binder puede propagar la excepción directa o envuelta; se acepta ambas.
    private fun assertConsultaInvalida(operacion: () -> Unit) {
        try {
            operacion()
        } catch (e: Exception) {
            val esInvalida = e is IllegalArgumentException ||
                e.cause is IllegalArgumentException
            assertTrue("Se esperaba IllegalArgumentException, fue $e", esInvalida)
            return
        }
        fail("La consulta inválida debió lanzar IllegalArgumentException.")
    }

    private fun assertSoloLectura(operacion: () -> Unit) {
        try {
            operacion()
        } catch (e: Exception) {
            val esSoloLectura = e is UnsupportedOperationException ||
                e.cause is UnsupportedOperationException
            assertTrue("Se esperaba UnsupportedOperationException, fue $e", esSoloLectura)
            return
        }
        fail("La operación de escritura debió lanzar UnsupportedOperationException.")
    }
}
