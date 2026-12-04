package com.expenseinterceptor.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room row for one transaction. Amounts are integer paise; see
 * [com.expenseinterceptor.domain.model.Money].
 */
@Entity(
  tableName = "expenses",
  indices = [Index(value = ["timestamp"]), Index(value = ["dedupeKey"], unique = true)],
)
data class ExpenseEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val amountMinor: Long,
  val merchant: String,
  val category: String,
  val title: String? = null,
  /** Epoch milliseconds of the transaction. */
  val timestamp: Long,
  val originalSms: String? = null,
  val bank: String,
  /** `DEBIT` or `CREDIT`. */
  val transactionType: String,
  /** Unique when present; null rows (manual entries, legacy rows) never conflict. */
  val dedupeKey: String? = null,
  /** `MINE`, `SPLIT`, `LENT` or `REPAYMENT`; see [com.expenseinterceptor.domain.model.Share]. */
  @ColumnInfo(defaultValue = "MINE") val share: String = "MINE",
  /** The user's own part of a split, in paise. */
  val myShareMinor: Long? = null,
  /** Who owes the user for a split, loan or repayment. */
  val person: String? = null,
  /** Last digits of the account or card named in the SMS. */
  val account: String? = null,
  val note: String? = null,
  /** File name of a receipt photo under the app's private `receipts` folder. */
  val photoPath: String? = null,
  val latitude: Double? = null,
  val longitude: Double? = null,
)
