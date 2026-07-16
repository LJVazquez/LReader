package com.lviewer.data

import java.io.File

data class GridItem(val id: Int, val title: String, val content: String)

data class ComicPage(
    val index: Int,
    val fileName: String,
    val cacheFile: File
)

data class OptionItem(val id: String, val icon: String, val title: String, val description: String)

fun getMockItems(): List<GridItem> = listOf(
    GridItem(0, "Watchmen", "Disposición de elementos en pantalla usando componentes de Material 3."),
    GridItem(1, "Sandman", "Paleta de colores dinámica basada en el wallpaper del dispositivo."),
    GridItem(2, "Maus", "Configuración de fuentes y estilos de texto tipográfico."),
    GridItem(3, "Batman: The Dark Knight Returns", "Organización del espacio y alineación de componentes."),
    GridItem(4, "Saga", "Manejo del ciclo de vida de actividades y fragmentos."),
    GridItem(5, "Persepolis", "Definición e implementación de temas claro y oscuro."),
    GridItem(6, "Calvin & Hobbes", "Componentes de navegación y transiciones de pantalla."),
    GridItem(7, "One Piece", "Persistencia de datos con almacenamiento local y remoto."),
    GridItem(8, "Hellboy", "Gestión de dependencias con inyección manual."),
    GridItem(9, "Asterix", "Pruebas unitarias y de integración en Android.")
)

fun getMockOptions(): List<OptionItem> = listOf(
    OptionItem("profile", "👤", "Perfil", "Ver y editar tu perfil de usuario"),
    OptionItem("notifications", "🔔", "Notificaciones", "Configurar tus preferencias de notificación"),
    OptionItem("appearance", "🌙", "Apariencia", "Cambiar entre tema claro y oscuro"),
    OptionItem("about", "ℹ️", "Acerca de", "Información de la aplicación y versión"),
)
