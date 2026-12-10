# Plantilla — ViewModel

## Pantalla Compose (preferido para pantallas nuevas)

```kotlin
class <Pantalla>ViewModel(
    private val <casoDeUso>: <CasoDeUso>
) : ViewModel() {

    private val _state = MutableStateFlow(<Pantalla>State())
    val state: StateFlow<<Pantalla>State> = _state

    fun on<Accion>(...) {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true)
            runCatching { <casoDeUso>(...) }
                .onSuccess { _state.value = _state.value.copy(loading = false, ...) }
                .onFailure { _state.value = _state.value.copy(loading = false, error = ...) }
        }
    }
}
```

## Pantalla con Views (estilo existente)

```kotlin
class <Pantalla>ViewModel(
    private val <casoDeUso>: <CasoDeUso>,
    uiDispatcher: CoroutineDispatcher
) : ScopedViewModel(uiDispatcher) {

    sealed class UiModel {
        object Loading : UiModel()
        data class Content(val items: List<Movie>) : UiModel()
        object Error : UiModel()
    }

    private val _model = MutableLiveData<UiModel>()
    val model: LiveData<UiModel> get() = _model
}
```

Prohibido en un ViewModel:

- instanciar SDKs (`FirebaseAI.instance`, `Retrofit.Builder`, `Room.databaseBuilder`);
- `android.util.Log`;
- llamar a un DataSource o a Retrofit directamente (siempre vía caso de uso);
- textos de usuario en duro (van a `strings.xml`; los prompts a `ChatPrompts`).
