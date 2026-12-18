package com.duoc.pizzeriaapp.providers

import android.content.ContentProvider
import android.content.ContentUris
import android.content.ContentValues
import android.content.UriMatcher
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.provider.BaseColumns
import com.duoc.pizzeriaapp.modelo.Pedido
import com.duoc.pizzeriaapp.repositorio.RepositorioProvider

// Provider de solo lectura sobre la instantánea en memoria de los pedidos.
// query() corre en un hilo de Binder: solo se lee StateFlow.value (snapshot
// inmutable), sin collect ni operaciones bloqueantes.
class PedidoContentProvider : ContentProvider() {

    private val matcher = UriMatcher(UriMatcher.NO_MATCH).apply {
        addURI(AUTHORITY, RUTA_PEDIDOS, PEDIDOS)
        addURI(AUTHORITY, "$RUTA_PEDIDOS/#", PEDIDO_POR_ID)
    }

    // Sin trabajo pesado: el provider puede instanciarse antes de la app.
    override fun onCreate(): Boolean = true

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor {
        val columnas = projection ?: COLUMNAS
        // Contrato estricto: solo columnas conocidas y sin filtros/orden.
        require(columnas.all { it in COLUMNAS }) {
            "Columnas no permitidas"
        }
        require(selection == null && selectionArgs == null && sortOrder == null) {
            "Parámetros no soportados"
        }
        // Acceso único a pedidos: nunca se instancia otro repositorio.
        val repositorio = RepositorioProvider.pedidos
        val pedidos: List<Pedido> = when (matcher.match(uri)) {
            PEDIDOS -> repositorio.pedidos.value
            PEDIDO_POR_ID -> listOfNotNull(RepositorioProvider.pedidos.obtenerPorId(ContentUris.parseId(uri).toInt()))
            else -> throw IllegalArgumentException("URI no soportada: $uri")
        }

        val cursor = MatrixCursor(columnas)
        for (pedido in pedidos) {
            cursor.addRow(fila(pedido, columnas))
        }
        return cursor
    }

    private fun fila(pedido: Pedido, columnas: Array<out String>): Array<Any?> =
        columnas.map { columna ->
            when (columna) {
                BaseColumns._ID -> pedido.id
                COLUMNA_CLIENTE -> pedido.cliente.nombre
                COLUMNA_ESTADO -> pedido.estado.descripcion
                COLUMNA_REPARTIDOR -> pedido.repartidor?.nombre
                COLUMNA_ZONA -> pedido.repartidor?.zona ?: pedido.cliente.zona
                COLUMNA_DISTANCIA -> pedido.repartidor?.distanciaKm
                COLUMNA_FECHA -> pedido.fecha.toString()
                COLUMNA_TOTAL -> pedido.calcularTotal()
                COLUMNA_NOTAS -> pedido.notas
                else -> null
            }
        }.toTypedArray()

    override fun getType(uri: Uri): String = when (matcher.match(uri)) {
        PEDIDOS -> "vnd.android.cursor.dir/$RUTA_PEDIDOS"
        PEDIDO_POR_ID -> "vnd.android.cursor.item/$RUTA_PEDIDOS"
        else -> throw IllegalArgumentException("URI no soportada: $uri")
    }

    // Sin escritura: el provider expone únicamente lectura.
    override fun insert(uri: Uri, values: ContentValues?): Uri =
        throw UnsupportedOperationException("PedidoContentProvider es de solo lectura.")

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?
    ): Int = throw UnsupportedOperationException("PedidoContentProvider es de solo lectura.")

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int =
        throw UnsupportedOperationException("PedidoContentProvider es de solo lectura.")

    companion object {
        const val AUTHORITY = "com.duoc.pizzeriaapp.provider"
        const val PERMISO_LECTURA = "com.duoc.pizzeriaapp.permission.LEER_PEDIDOS"

        private const val RUTA_PEDIDOS = "pedidos"
        private const val PEDIDOS = 1
        private const val PEDIDO_POR_ID = 2

        val COLUMNAS = arrayOf(
            BaseColumns._ID,
            "cliente",
            "estado",
            "repartidor",
            "zona",
            "distancia_km",
            "fecha",
            "total",
            "notas"
        )

        private const val COLUMNA_CLIENTE = "cliente"
        private const val COLUMNA_ESTADO = "estado"
        private const val COLUMNA_REPARTIDOR = "repartidor"
        private const val COLUMNA_ZONA = "zona"
        private const val COLUMNA_DISTANCIA = "distancia_km"
        private const val COLUMNA_FECHA = "fecha"
        private const val COLUMNA_TOTAL = "total"
        private const val COLUMNA_NOTAS = "notas"
    }
}
