package com.example.manicero.viewmodel

import android.app.Application
import androidx.lifecycle.SavedStateHandle
import com.example.manicero.model.Producto
import com.example.manicero.repository.ProductoRepository
import io.kotest.matchers.shouldBe
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.just
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProductoFormViewModelTest {

    private val aplicacion = mockk<Application>(relaxed = true)
    private val repositorio = mockk<ProductoRepository>()

    private val existente = Producto(
        id = 5,
        nombre = "Almendras",
        categoria = "Frutos secos",
        precio = 2990,
        stock = 25,
        codigoQr = "OYL-001",
        descripcion = "Naturales",
        presentacion = "250 g"
    )

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    private fun crearNuevo() = ProductoFormViewModel(aplicacion, SavedStateHandle(), repositorio)

    private fun crearEdicion(): ProductoFormViewModel {
        coEvery { repositorio.buscarPorId(5) } returns existente
        return ProductoFormViewModel(aplicacion, SavedStateHandle(mapOf("id" to 5)), repositorio)
    }

    private fun llenar(viewModel: ProductoFormViewModel) {
        viewModel.actualizar {
            it.copy(
                nombre = "  Maní ",
                categoria = "Frutos secos",
                precio = "1990",
                stock = "30",
                presentacion = " 300 g ",
                descripcion = " Tostado "
            )
        }
    }

    @Test
    fun `un producto nuevo parte vacio y marcado como nuevo`() {
        val viewModel = crearNuevo()

        viewModel.form.value.esNuevo shouldBe true
        viewModel.form.value.nombre shouldBe ""
        coVerify(exactly = 0) { repositorio.buscarPorId(any()) }
    }

    @Test
    fun `al editar carga los datos del producto en el formulario`() {
        val viewModel = crearEdicion()

        viewModel.form.value.esNuevo shouldBe false
        viewModel.form.value.nombre shouldBe "Almendras"
        viewModel.form.value.categoria shouldBe "Frutos secos"
        viewModel.form.value.precio shouldBe "2990"
        viewModel.form.value.stock shouldBe "25"
        viewModel.form.value.presentacion shouldBe "250 g"
        viewModel.form.value.descripcion shouldBe "Naturales"
    }

    @Test
    fun `actualizar modifica el estado del formulario`() {
        val viewModel = crearNuevo()

        viewModel.actualizar { it.copy(nombre = "Maní", precio = "1990") }

        viewModel.form.value.nombre shouldBe "Maní"
        viewModel.form.value.precio shouldBe "1990"
    }

    @Test
    fun `guardar con datos invalidos muestra errores y no llama al servidor`() {
        val viewModel = crearNuevo()

        viewModel.guardar()

        viewModel.form.value.intento shouldBe true
        viewModel.form.value.errNombre shouldBe "El nombre es obligatorio"
        viewModel.form.value.errCategoria shouldBe "Elige una categoría"
        viewModel.form.value.guardado shouldBe false
        coVerify(exactly = 0) { repositorio.guardar(any()) }
    }

    @Test
    fun `un precio que no es numero impide guardar`() {
        val viewModel = crearNuevo()
        llenar(viewModel)
        viewModel.actualizar { it.copy(precio = "abc") }

        viewModel.guardar()

        viewModel.form.value.errPrecio shouldBe "Ingresa solo números"
        coVerify(exactly = 0) { repositorio.guardar(any()) }
    }

    @Test
    fun `guardar un producto nuevo envia los datos limpios con un codigo nuevo`() {
        val enviado = slot<Producto>()
        coEvery { repositorio.nuevoCodigo() } returns "OYL-007"
        coEvery { repositorio.guardar(capture(enviado)) } returns true
        val viewModel = crearNuevo()
        llenar(viewModel)

        viewModel.guardar()

        enviado.captured.nombre shouldBe "Maní"
        enviado.captured.categoria shouldBe "Frutos secos"
        enviado.captured.precio shouldBe 1990
        enviado.captured.stock shouldBe 30
        enviado.captured.presentacion shouldBe "300 g"
        enviado.captured.descripcion shouldBe "Tostado"
        enviado.captured.codigoQr shouldBe "OYL-007"
        viewModel.form.value.guardado shouldBe true
        viewModel.form.value.cargando shouldBe false
    }

    @Test
    fun `guardar al editar actualiza el producto y conserva su id y su codigo`() {
        val enviado = slot<Producto>()
        coEvery { repositorio.actualizar(capture(enviado)) } returns true
        val viewModel = crearEdicion()
        viewModel.actualizar { it.copy(precio = "3500") }

        viewModel.guardar()

        enviado.captured.id shouldBe 5
        enviado.captured.codigoQr shouldBe "OYL-001"
        enviado.captured.precio shouldBe 3500
        enviado.captured.nombre shouldBe "Almendras"
        viewModel.form.value.guardado shouldBe true
        coVerify(exactly = 0) { repositorio.guardar(any()) }
    }
    @Test
    fun `guardar muestra un error si el servidor falla y no marca como guardado`() {
        coEvery { repositorio.nuevoCodigo() } returns "OYL-007"
        coEvery { repositorio.guardar(any()) } returns false
        val viewModel = crearNuevo()
        llenar(viewModel)

        viewModel.guardar()

        viewModel.form.value.guardado shouldBe false
        viewModel.form.value.cargando shouldBe false
        viewModel.form.value.error shouldBe "No se pudo guardar el producto. Revisa la conexión con el servidor"
    }

    @Test
    fun `editar muestra un error si el servidor falla`() {
        coEvery { repositorio.actualizar(any()) } returns false
        val viewModel = crearEdicion()

        viewModel.guardar()

        viewModel.form.value.guardado shouldBe false
        viewModel.form.value.error shouldBe "No se pudo guardar el producto. Revisa la conexión con el servidor"
    }
}