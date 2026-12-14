# Reporte Arquitectónico y Guía de Defensa Técnica — Todo-Rojo-APP

**Universidad Politécnica de Chiapas**  
**Carrera:** Ingeniería en Tecnologías de la Información e Innovación Digital  
**Asignatura:** Desarrollo de Aplicaciones Móviles / Concurrentes  
**Alumno:** Russell Diosmany Gutiérrez Gómez (Matrícula: 253459)  
**Proyecto:** `Todo-Rojo-APP` — Aplicación Android Interactiva con Arquitectura MVVM y Persistencia Local  

---

## 1. Fase 1: Especificación de Requisitos y Modelo de Datos

### 1.1 Matriz de Trazabilidad de Requisitos Funcionales (RF — Entregable 1)

| ID | Requisito Oficial | Implementación Exacta en el Proyecto |
| :--- | :--- | :--- |
| **RF-1** | **Carga de Datos Semilla**: Al iniciar la aplicación por primera vez, cargar una lista base de actividades predeterminadas (`"Leer 20 mins"`, `"Correr"`, `"Hacer ejercicio"`, `"Hidratación 2L"`) desde memoria o archivo JSON local. | `SeedHabitDataSource.kt` lee automáticamente `res/raw/seed_habits.json` cuando DataStore está vacío (con opción de restaurar semilla desde la barra superior). |
| **RF-2** | **Gestión de Actividades (Vista 1)**: Visualizar la lista de actividades del mes y permitir agregar nuevas actividades personalizadas (además de filtrar y eliminar). | `ActivitiesScreen.kt` + componentes stateless `HabitFormCard` (`OutlinedTextField`, `FilterChip`, `Slider`), `HabitFilterSection` y `HabitItemCard`. |
| **RF-3** | **Registro Diario en Matriz (Vista 2)**: Presentar una cuadrícula donde las filas representan los 30 días del mes y las columnas las actividades creadas. | `MatrixScreen.kt` renderiza la tabla bidimensional 30 días × hábitos activos con scroll horizontal y vertical simultáneo y porcentaje logrado por día. |
| **RF-4** | **Persistencia de Progreso**: Guardar localmente cada marca o desmarca diaria usando Jetpack DataStore o SharedPreferences, actualizando el registro general del mes. | `HabitPreferencesDataSource.kt` persiste asíncronamente en **Jetpack DataStore (Preferences)** y `TrackerRepository.kt` reemite el `Flow<MonthProgress>` como Single Source of Truth. |
| **RF-5** | **Visualización Gráfica (Vista 3)**: Renderizar una gráfica del rendimiento mensual trazando una curva basada en el total de actividades realizadas por cada día en tiempo real. | `MonthlyPerformanceCurveCard` en `StatComponents.kt` traza una curva cúbica suave con área degradada sobre **Jetpack Compose `Canvas`** alimentada por `dailyCurvePoints` desde `HabitViewModel`, acompañada de anillo animado, KPIs ponderados, rachas y ranking. |

### 1.2 Matriz de Trazabilidad de Requisitos No Funcionales (RNF — Entregable 1)

| ID | Requisito Oficial | Cumplimiento Verificado |
| :--- | :--- | :--- |
| **RNF-1** | **Arquitectura MVVM**: Estructurar estrictamente bajo Model-View-ViewModel separando Presentación de Datos. | Separación total: `presentation` (`Composables stateless`, `HabitTrackerUiState`, `HabitViewModel` con Backing Property `_uiState`/`uiState`) y `data` (`TrackerRepository`, `HabitPreferencesDataSource`, `SeedHabitDataSource`). |
| **RNF-2** | **Interfaz Declarativa**: Lista de actividades, matriz de días y gráfica construidas 100% nativamente con Jetpack Compose. | 100% Jetpack Compose + Material Design 3 (`TodoRojoTheme`), incluyendo la curva mensual dibujada nativamente con Compose `Canvas` sin librerías externas de terceros. |
| **RNF-3** | **Restricción de Bases de Datos**: Prohibido usar SQLite o Room. | 0 dependencias de SQLite o Room en `app/build.gradle.kts`. |
| **RNF-4** | **Almacenamiento Local**: Persistencia exclusiva mediante Jetpack DataStore y colecciones en memoria. | Uso exclusivo de `androidx.datastore:datastore-preferences` + colecciones inmutables en memoria transformadas con `Flow` y `StateFlow`. |
| **RNF-5** | **Restricción de Conectividad**: Funcionamiento 100% offline sin APIs externas ni servicios remotos. | Sin librerías HTTP/red y sin permiso `android.permission.INTERNET` en `AndroidManifest.xml`. |

- **Diseño Visual de Referencia (Figma Entregable 2)**: https://www.figma.com/design/JU0Zmy6V6WBysUwGyVl49N/Sin-t%C3%ADtulo?node-id=0-1&t=tNR44kXqgzeH1hKq-1

### 1.3 Modelo de Datos Inicial (Semilla) y Estructura de Estado

- **Entidades Persistentes (`domain/model/TrackerData.kt`)**:
  - `HabitActivity(id, name, category, priority, targetDaysPerMonth)`
  - `MonthProgress(monthName, totalDaysInMonth, activities, dailyCompletions)`
- **Estructura de Estado de UI (`presentation/state/HabitTrackerUiState.kt`)**:
  - `HabitTrackerUiState`: `data class` inmutable anotada con `@Immutable` que contiene las colecciones ya transformadas y textos numéricos pre-formateados (`visibleHabits`, `matrixRows`, `stats: HabitStatsUiModel`), evitando cualquier cálculo de negocio dentro de los `@Composable`.

---

## 2. Fase 2: Diseño de Arquitectura y Flujo Reactivo

### 2.1 Diagrama de Flujo entre Capas (`Presentation` ↔ `Data`)

```mermaid
sequenceDiagram
    participant U as Usuario
    participant C as Composable Stateless (UI)
    participant VM as HabitViewModel
    participant R as TrackerRepository
    participant DS as HabitPreferencesDataSource (DataStore)
    participant SD as SeedHabitDataSource (JSON Raw)

    Note over VM,SD: Arranque inicial reactivo
    VM->>R: collect(progressFlow)
    R->>DS: storedProgressFlow
    alt Sin datos previos en DataStore
        R->>SD: loadSeedProgress() (seed_habits.json)
        SD-->>R: MonthProgress semilla
    else Con datos guardados
        DS-->>R: MonthProgress normalizado
    end
    R-->>VM: Emite MonthProgress
    VM->>VM: recomputeDerivedState() -> _uiState.update
    VM-->>C: uiState (collectAsStateWithLifecycle)

    Note over U,DS: Interacción del usuario (Ciclo UDF)
    U->>C: Marca Checkbox (Día 5, Hábito X)
    C->>VM: onToggleActivityCompletion(5, id)
    VM->>R: saveProgress(updatedProgress)
    R->>DS: dataStore.edit { JSON }
    DS-->>R: Emite nuevo Preferences Flow
    R-->>VM: Emite nuevo MonthProgress
    VM->>VM: Recalcula metas, rachas y ranking
    VM-->>C: Reemite HabitTrackerUiState inmutable -> Recomposición UI
```

### 2.2 Modularización de Composables (*State Hoisting*)

- **Único punto con acceso al `ViewModel`**: `MainTrackerScreen(viewModel)` suscribe `val uiState by viewModel.uiState.collectAsStateWithLifecycle()`.
- **Pantallas 100% Stateless**: `MainTrackerContent`, `ActivitiesScreen`, `MatrixScreen` y `StatsScreen` reciben exclusivamente parámetros inmutables y lambdas `() -> Unit` / `(T) -> Unit`.
- **Componentes Reutilizables (`presentation/components/`)**:
  1. `MonthOverviewBanner`: Resumen mensual con píldoras de estado.
  2. `HabitFormCard`: Integra `OutlinedTextField`, `FilterChip`, `Slider`, `Button` y `AnimatedVisibility`.
  3. `HabitFilterSection`: Buscador reactivo + `LazyRow` de `FilterChip` reutilizado entre `ActivitiesScreen` y `MatrixScreen`.
  4. `HabitItemCard`: Tarjeta animada (`animateFloatAsState`, `animateColorAsState`) reutilizada en `ActivitiesScreen` (con botón eliminar) y en `StatsScreen` (modo ranking sin botón eliminar).
  5. `AnimatedProgressRing`, `StatMetricCard`, `CategoryBreakdownRow` y `EmptyStateCard`.

---

## 3. Fase 3: Guía para la Defensa Técnica en Vivo

### 3.1 Respuesta Exacta para la "Pregunta de Control" (Ciclo UDF Línea por Línea)

Si el docente pregunta: **"Explícame línea por línea cómo fluye un evento desde una acción del usuario hasta la recomposición del estado"**, sigue estos 6 pasos exactos en el código:

1. **Acción en el Composable Stateless (`MatrixScreen.kt`, función `MatrixDayRow`)**:
   - El `Checkbox` NO muta ningún estado local. En su `onCheckedChange` invoca la lambda elevada:
     `onToggleCompletion(row.dayNumber, habit.id)`.
2. **Elevación hasta la Raíz (`MainTrackerScreen.kt`)**:
   - `MainTrackerScreen` conectó esa lambda por referencia de método a `viewModel::onToggleActivityCompletion`.
3. **Procesamiento en el ViewModel (`HabitViewModel.kt`, `onToggleActivityCompletion`)**:
   - El `ViewModel` toma una copia inmutable del mapa `dailyCompletions`: si el `activityId` ya estaba en ese día lo quita (`dayCompletions - activityId`), si no estaba lo agrega (`dayCompletions + activityId`), creando un nuevo `MonthProgress` con `.copy(...)` sin mutar colecciones existentes.
4. **Persistencia Asíncrona en Capa `Data` (`TrackerRepository.kt` → `HabitPreferencesDataSource.kt`)**:
   - Dentro de `viewModelScope.launch`, llama a `repository.saveProgress(updatedProgress)`, que escribe el JSON en **Jetpack DataStore** mediante `context.habitDataStore.edit { ... }` en un hilo de I/O seguro sin bloquear el hilo principal.
5. **Reemisión desde la Fuente Única de Verdad (`observePersistedProgress` en `HabitViewModel.kt`)**:
   - Como DataStore es reactivo, `context.habitDataStore.data` emite automáticamente la preferencia actualizada → `TrackerRepository.progressFlow` la transforma a `MonthProgress` → el `collect` en `HabitViewModel` recibe el nuevo objeto y ejecuta `_uiState.update { recomputeDerivedState(...) }`.
   - Aquí se recalculan porcentajes individuales, puntaje ponderado, rachas y filas de matriz, emitiendo una nueva instancia inmutable por la propiedad pública `val uiState: StateFlow<HabitTrackerUiState> = _uiState.asStateFlow()` (**Backing Property**).
6. **Recomposición Inteligente en Compose (`MainTrackerScreen.kt`)**:
   - `val uiState by viewModel.uiState.collectAsStateWithLifecycle()` detecta el cambio de valor en `StateFlow` y Jetpack Compose recompone únicamente los nodos cuyos parámetros `@Immutable` cambiaron (la fila del día marcado, la barra de progreso del hábito y las estadísticas).

---

### 3.2 Guía Rápida para la "Modificación Express" en Vivo

Aquí tienes los cambios más comunes que suelen pedir en defensa oral y dónde hacerlos en menos de 1 minuto:

1. **"Agrega una nueva categoría de hábito (ej. Finanzas)"**:
   - En `TrackerData.kt`: agrega `FINANCE` a `enum class HabitCategory`.
   - En `strings.xml`: agrega `<string name="category_finance">Finanzas</string>`.
   - En `HabitTrackerUiState.kt`: agrega `HabitCategory.FINANCE -> R.string.category_finance` en `HabitCategory.labelResId`.
   - *Gracias al uso de `HabitCategory.entries`, aparecerá automáticamente en el formulario, filtros y estadísticas.*

2. **"Cambia el mínimo o máximo de días del Slider de meta mensual (ej. de 1 a 30 días)"**:
   - En `TrackerData.kt`, dentro de `HabitActivity.Companion`: cambia `const val MIN_TARGET_DAYS = 5` a `1`. Todo el `Slider` y las validaciones del `ViewModel` se ajustan automáticamente porque leen esa constante.

3. **"Agrega un botón o contador extra en Estadísticas (ej. mostrar total de hábitos activos)"**:
   - En `StatsScreen.kt`: `totalHabitsCount` ya llega como parámetro inmutable; basta con mostrar un `StatMetricCard` adicional reutilizando el componente existente de `StatComponents.kt`.

4. **"Cambia la longitud mínima permitida al validar el nombre de un hábito"**:
   - En `HabitViewModel.kt`, al final en `companion object`: modifica `private const val MIN_HABIT_NAME_LENGTH = 3` al número que solicite el docente.
