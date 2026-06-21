package com.churchfinances.offline.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.churchfinances.offline.AppContainer
import com.churchfinances.offline.ui.navigation.AppNavGraph
import com.churchfinances.offline.ui.theme.ChurchFinancesTheme

@Composable
fun ChurchFinancesApp(
    appContainer: AppContainer,
    modifier: Modifier = Modifier
) {
    ChurchFinancesTheme(darkTheme = true) {
        AppNavGraph(
            repository = appContainer.repository,
            modifier = modifier
        )
    }
}
