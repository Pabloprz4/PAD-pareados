
package com.example.ars.di

import com.example.ars.core.network.CatalogoRemoto
import com.example.ars.core.network.crearClienteSupabase
import com.example.ars.features.colecciones.data.repository.FavoritosRepositoryLocal
import com.example.ars.features.colecciones.domain.repository.FavoritosRepository
import com.example.ars.features.colecciones.domain.usecase.AlternarFavoritaUseCase
import com.example.ars.features.colecciones.domain.usecase.ObtenerFavoritasUseCase
import com.example.ars.features.cuenta.data.CuentaRepositorySupabase
import com.example.ars.features.cuenta.domain.CuentaRepository
import com.example.ars.features.escaner.data.repository.CatalogoRepositoryImpl
import com.example.ars.features.escaner.data.repository.CatalogoRepositorySupabase
import com.example.ars.features.escaner.domain.repository.CatalogoRepository
import com.example.ars.features.escaner.domain.usecase.InterpretarQrUseCase
import com.example.ars.features.escaner.domain.usecase.ValidarQrUseCase
import com.example.ars.features.escaner.domain.usecase.RegistrarObraUseCase
import com.example.ars.features.escaner.domain.usecase.ObtenerObrasUseCase
import com.example.ars.features.museos.domain.usecase.RegistrarVisitaMuseoUseCase

import com.example.ars.features.home.data.repository.HomeRepositoryImpl
import com.example.ars.features.home.data.repository.HomeRepositorySupabase
import com.example.ars.features.home.domain.repository.HomeRepository
import com.example.ars.features.home.domain.usecase.ObtenerCriaturasUseCase

import com.example.ars.features.museos.data.repository.MuseosRepositoryImpl
import com.example.ars.features.museos.data.repository.MuseosRepositorySupabase
import com.example.ars.features.museos.domain.repository.MuseosRepository
import com.example.ars.features.museos.domain.usecase.ObtenerCatalogoMuseosUseCase

import com.example.ars.features.home.domain.repository.ProgresoRepository
import com.example.ars.features.home.data.repository.ProgresoRepositoryImpl
import com.example.ars.features.home.data.repository.ProgresoRepositorySupabase

import com.example.ars.features.home.domain.usecase.ObtenerProgresoUseCase
import com.example.ars.features.home.domain.usecase.ElegirCriaturaInicialUseCase

import com.example.ars.features.remezclas.data.repository.GeneradorRemezclasCloudflare
import com.example.ars.features.remezclas.data.repository.RemezclasRepositorySupabase
import com.example.ars.features.remezclas.domain.usecase.DescargarRemezclaUseCase
import com.example.ars.features.remezclas.domain.usecase.GenerarRemezclaUseCase
import com.example.ars.features.remezclas.domain.usecase.GuardarRemezclaUseCase
import com.example.ars.features.remezclas.domain.usecase.ListarRemezclasUseCase
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout

private val clienteSupabase by lazy { crearClienteSupabase() }
private val httpRemezclas by lazy {
    HttpClient {
        followRedirects = false
        install(HttpTimeout)
    }
}

interface AppContainer {
    val cuentaRepository: CuentaRepository
    fun paraCuenta(usuarioId: String): AppContainer

    // Home
    val obtenerCriaturasUseCase: ObtenerCriaturasUseCase

    // Escáner
    val validarQrUseCase: ValidarQrUseCase
    val registrarObraUseCase: RegistrarObraUseCase
    val obtenerObrasUseCase: ObtenerObrasUseCase
    val registrarVisitaMuseoUseCase: RegistrarVisitaMuseoUseCase

    // Museos
    val obtenerCatalogoMuseosUseCase: ObtenerCatalogoMuseosUseCase

    //Progresos
    val progresoRepository: ProgresoRepository

    // Remezclas
    val generarRemezclaUseCase: GenerarRemezclaUseCase
    val guardarRemezclaUseCase: GuardarRemezclaUseCase
    val listarRemezclasUseCase: ListarRemezclasUseCase
    val descargarRemezclaUseCase: DescargarRemezclaUseCase

    // Favoritas
    val obtenerFavoritasUseCase: ObtenerFavoritasUseCase
    val alternarFavoritaUseCase: AlternarFavoritaUseCase

    //Criaturas iniciales
    val obtenerProgresoUseCase: ObtenerProgresoUseCase
    val elegirCriaturaInicialUseCase: ElegirCriaturaInicialUseCase
}

class DefaultAppContainer(private val usuarioId: String? = null) : AppContainer {

    private val supabase get() = clienteSupabase

    override val cuentaRepository: CuentaRepository by lazy { CuentaRepositorySupabase(supabase) }

    override fun paraCuenta(usuarioId: String): AppContainer = DefaultAppContainer(usuarioId)

    private val catalogoRemoto by lazy {
        CatalogoRemoto(supabase)
    }

    private val homeRepository: HomeRepository by lazy {
        // si Supabase no responde se usan los datos locales
        HomeRepositorySupabase(catalogoRemoto, respaldoLocal = HomeRepositoryImpl())
    }

    override val obtenerCriaturasUseCase: ObtenerCriaturasUseCase by lazy {
        ObtenerCriaturasUseCase(repository = homeRepository)
    }

    // Inicio, Museos y el escáner comparten el catálogo
    private val museosRepository: MuseosRepository by lazy {
        MuseosRepositorySupabase(catalogoRemoto, respaldoLocal = MuseosRepositoryImpl())
    }

    // Repositorio del Escáner
    private val catalogoRepository: CatalogoRepository by lazy {
        CatalogoRepositorySupabase(
            catalogoRemoto = catalogoRemoto,
            museosRepository = museosRepository,
            respaldoLocal = CatalogoRepositoryImpl(museosRepository = museosRepository)
        )
    }

    override val validarQrUseCase: ValidarQrUseCase by lazy {
        ValidarQrUseCase(
            interpretarQrUseCase = InterpretarQrUseCase(),
            catalogoRepository = catalogoRepository
        )
    }

    override val registrarObraUseCase: RegistrarObraUseCase by lazy {
        RegistrarObraUseCase(progresoRepository, homeRepository, catalogoRepository)
    }

    override val obtenerObrasUseCase: ObtenerObrasUseCase by lazy {
        ObtenerObrasUseCase(catalogoRepository)
    }

    override val registrarVisitaMuseoUseCase: RegistrarVisitaMuseoUseCase by lazy {
        RegistrarVisitaMuseoUseCase(progresoRepository, homeRepository, catalogoRepository)
    }

    override val obtenerCatalogoMuseosUseCase: ObtenerCatalogoMuseosUseCase by lazy {
        ObtenerCatalogoMuseosUseCase(museosRepository, catalogoRepository, obtenerProgresoUseCase)
    }


    //Progresos
    override val progresoRepository: ProgresoRepository by lazy {
        // si entras como invitado, la partida se queda en el dispositivo
        if (usuarioId == null) ProgresoRepositoryImpl()
        else ProgresoRepositorySupabase(supabase, usuarioId)
    }

    // Favoritas: se guardan en el dispositivo, una lista por cuenta
    private val favoritosRepository: FavoritosRepository by lazy {
        FavoritosRepositoryLocal(usuarioId)
    }

    override val obtenerFavoritasUseCase: ObtenerFavoritasUseCase by lazy {
        ObtenerFavoritasUseCase(favoritosRepository)
    }

    override val alternarFavoritaUseCase: AlternarFavoritaUseCase by lazy {
        AlternarFavoritaUseCase(favoritosRepository)
    }

    private val remezclasRepository by lazy { RemezclasRepositorySupabase(supabase) }

    override val generarRemezclaUseCase by lazy {
        GenerarRemezclaUseCase(GeneradorRemezclasCloudflare(supabase, httpRemezclas))
    }
    override val guardarRemezclaUseCase by lazy { GuardarRemezclaUseCase(remezclasRepository) }
    override val listarRemezclasUseCase by lazy { ListarRemezclasUseCase(remezclasRepository) }
    override val descargarRemezclaUseCase by lazy { DescargarRemezclaUseCase(remezclasRepository) }

    //Criaturas iniciales
    override val obtenerProgresoUseCase: ObtenerProgresoUseCase by lazy {
        ObtenerProgresoUseCase(
            repository = progresoRepository,
            museosRepository = museosRepository,
            catalogoRepository = catalogoRepository
        )
    }

    override val elegirCriaturaInicialUseCase: ElegirCriaturaInicialUseCase by lazy {
        ElegirCriaturaInicialUseCase(
            repository = progresoRepository
        )
    }
}
