/**
 * AddPersonUseCase
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.bill.domain.usecase

import com.billsplitter.app.feature.bill.domain.model.Person
import com.billsplitter.app.feature.bill.domain.repository.BillRepository

val PersonEmojis = listOf("😊", "😎", "🤩", "🥳", "🌟", "🦁", "🐯", "🦊", "🐧", "🦄", "🐉", "🐻")
const val AvatarColorCount = 8

/** Returns false when the name is blank or already taken. */
class AddPersonUseCase(private val repository: BillRepository) {
    operator fun invoke(rawName: String): Boolean {
        val name = rawName.trim()
        val current = repository.bill.value.people
        if (name.isEmpty() || current.any { it.name == name }) return false
        val index = current.size
        val nextId = "p" + ((current.mapNotNull { it.id.drop(1).toIntOrNull() }.maxOrNull() ?: -1) + 1)
        repository.update {
            it.copy(people = it.people + Person(nextId, name, PersonEmojis[index % PersonEmojis.size], index % AvatarColorCount))
        }
        return true
    }
}
