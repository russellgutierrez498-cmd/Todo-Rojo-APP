# Reporte Arquitectónico y Guía de Defensa Técnica — Todo-Rojo-APP

**Universidad Politécnica de Chiapas**  
**Carrera:** Ingeniería en Tecnologías de la Información e Innovación Digital  
**Asignatura:** Desarrollo de Aplicaciones Móviles / Concurrentes  
**Alumno:** Russell Diosmany Gutiérrez Gómez (Matrícula: 253459)  
**Proyecto:** `Todo-Rojo-APP` — Aplicación Android Interactiva con Arquitectura MVVM y Persistencia Local  

---

## 1. Fase 1: Especificación de Requisitos y Modelo de Datos

### 1.1 Requisitos Funcionales (RF)

| ID | Requisito | Descripción Técnica |
| :--- | :--- | :--- |
| **RF-01** | Carga inicial de datos semilla | Al iniciar por primera vez (o al restaurar datos base), el sistema carga un conjunto predefinido de hábitos y registros iniciales desde el archivo local `res/raw/seed_habits.json`. |
| **RF-02** | Registro parametrizado de hábitos | El usuario puede registrar nuevos hábitos configurando **4 parámetros interdependientes**: nombre validado, categoría (`Salud`, `Ejercicio`, `Estudio`, `Productividad`, `Bienestar`), nivel de impacto/prioridad (`1x`, `2x`, `3x`) y meta mensual de días (`5` a `30` días mediante `Slider`). |
| **RF-03** | Validación de reglas de negocio | El `HabitViewModel` impide registrar hábitos vacíos, menores a 3 caracteres o con nombres duplicados, exponiendo retroalimentación visual en el formulario. |
| **RF-04** | Eliminación con integridad referencial | Al eliminar un hábito, el sistema depura simultáneamente todas sus marcas diarias asociadas en el mapa `dailyCompletions` para evitar datos huérfanos o métricas alteradas. |
| **RF-05** | Filtrado dinámico en memoria | El usuario puede filtrar la colección de hábitos combinando búsqueda textual en tiempo real y chips de categoría tanto en la lista como en la matriz. |
| **RF-06** | Matriz interactiva mensual | Cuadrícula bidimensional (30 días × hábitos visibles) con desplazamiento horizontal y vertical simultáneo para alternar el cumplimiento diario y visualizar el porcentaje logrado por día. |
| **RF-07** | Motor analítico y estadístico | Cálculo reactivo del porcentaje global de cumplimiento de metas (acotado `0%–100%`), puntaje ponderado por prioridad (`1x–3x`), racha actual, mejor racha histórica del mes, desglose por categoría y ranking ordenado de hábitos. |

### 1.2 Requisitos No Funcionales (RNF)

| ID | Atributo | Especificación |
| :--- | :--- | :--- |
| **RNF-01** | Operación 100% Offline | Prohibición absoluta de APIs externas; la app no declara permisos de red (`INTERNET`) en `AndroidManifest.xml`. |
| **RNF-02** | Persistencia Clave-Valor | Almacenamiento asíncrono y reactivo mediante **Jetpack DataStore (Preferences)** serializando estructuras con Gson, sin SQLite ni Room. |
| **RNF-03** | Arquitectura MVVM + UDF | Separación estricta entre `presentation` y `data`, garantizando flujo unidireccional de datos e inmutabilidad (`@Immutable`). |
| **RNF-04** | Supervivencia a Configuración | Todo el estado de pantalla (incluyendo borradores del formulario, pestaña seleccionada y filtros activos) reside en `HabitViewModel` y sobrevive a rotaciones de dispositivo. |
| **RNF-05** | Internacionalización / Limpieza | Ausencia total de cadenas fijas (*hardcoded strings*) en código Kotlin; uso exclusivo de `res/values/strings.xml` y cero *warnings* de compilación. |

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
