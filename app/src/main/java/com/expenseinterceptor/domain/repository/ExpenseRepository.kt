package com.expenseinterceptor.domain.repository

import com.expenseinterceptor.domain.model.DateRange
import com.expenseinterceptor.domain.model.Expense
import com.expenseinterceptor.domain.model.Money
import kotlinx.coroutines.flow.Flow

/** Outcome of saving one expense. */
sealed interface SaveResult {
  data class Saved(val id: Long) : SaveResult

  /** An expense from the same source SMS is already stored. */
  data object Duplicate : SaveResult
}

/** Counts reported after a bulk save. */
data class BulkSaveResult(val saved: Int, val skippedDuplicates: Int)

/** Storage for expenses. The domain and presentation layers depend only on this interface. */
@Suppress("TooManyFunctions")
interface ExpenseRepository {
  fun observe(range: DateRange): Flow<List<Expense>>

  suspend fun list(range: DateRange): List<Expense>

  /** What others owe the user across all dates: splits and loans less repayments. */
  fun observeOwed(): Flow<Money>

  suspend fun save(expense: Expense): SaveResult

  /**
   * Saves each expense unless an equivalent one (same SMS key, or same time/amount/merchant)
   * exists.
   */
  suspend fun saveAll(expenses: List<Expense>): BulkSaveResult

  suspend fun update(expense: Expense)

  /** Deletes all of [ids] in one step. */
  suspend fun delete(ids: List<Long>)

  /** Puts deleted expenses back with the ids they had. */
  suspend fun restore(expenses: List<Expense>)

  suspend fun deleteAll()

  /** The category most recently saved for [merchant], or null if none has been. */
  suspend fun lastCategoryFor(merchant: String): String?

  /** Which of [keys] are already stored; used to flag duplicates in a scan preview. */
  suspend fun existingDedupeKeys(keys: Collection<String>): Set<String>
}
