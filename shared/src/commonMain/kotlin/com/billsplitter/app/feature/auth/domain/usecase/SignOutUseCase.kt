/**
 * SignOutUseCase
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.auth.domain.usecase

import com.billsplitter.app.feature.auth.domain.repository.AuthRepository
import com.billsplitter.app.feature.pro.domain.repository.ProRepository

class SignOutUseCase(private val repository: AuthRepository, private val pro: ProRepository) {
    operator fun invoke() {
        repository.signOut()
        pro.clear() // never show the previous account's Pro state to the next user
    }
}
