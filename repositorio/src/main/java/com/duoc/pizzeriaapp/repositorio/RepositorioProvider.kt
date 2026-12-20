package com.duoc.pizzeriaapp.repositorio

import com.duoc.pizzeriaapp.servicio.DatosDemo
import com.duoc.pizzeriaapp.servicio.Pizzeria

// Punto de ensamblado manual: expone las cuatro implementaciones tipadas por
// interfaz y compartiendo la misma Pizzeria.
object RepositorioProvider {

    private val pizzeria: Pizzeria = DatosDemo.instancia

    val clientes: ClienteRepositorio = PizzeriaClienteRepositorio(pizzeria)
    val productos: ProductoRepositorio = PizzeriaProductoRepositorio(pizzeria)
    val pedidos: PedidoRepositorio = PizzeriaPedidoRepositorio(pizzeria)
    val empleados: EmpleadoRepositorio = PizzeriaEmpleadoRepositorio(pizzeria)
}
