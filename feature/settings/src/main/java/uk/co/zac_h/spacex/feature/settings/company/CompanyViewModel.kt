package uk.co.zac_h.spacex.feature.settings.company

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import uk.co.zac_h.spacex.core.common.UiState
import uk.co.zac_h.spacex.core.common.asUiState
import uk.co.zac_h.spacex.core.common.uiStateOf
import uk.co.zac_h.spacex.core.data.CompanyRepository
import uk.co.zac_h.spacex.core.model.Company
import javax.inject.Inject

@HiltViewModel
class CompanyViewModel @Inject constructor(
    private val repository: CompanyRepository,
) : ViewModel() {

    private val refresh = MutableStateFlow<UiState<Unit>>(UiState.Loading)

    val company: Flow<UiState<Company>> =
        repository.company.asUiState(refresh)

    init {
        getCompany()
    }

    /** Fetches the agency if the stored one is out of date. */
    fun getCompany() {
        uiStateOf { repository.refreshAgency() }
            .onEach { refresh.value = it }
            .launchIn(viewModelScope)
    }
}
