package com.expenseinterceptor.data.local

import com.expenseinterceptor.domain.model.Expense
import com.expenseinterceptor.domain.model.Money
import com.expenseinterceptor.domain.model.Share
import com.expenseinterceptor.domain.model.TransactionType

fun ExpenseEntity.toDomain(): Expense =
  Expense(
    id = id,
    amount = Money.ofMinor(amountMinor),
    merchant = merchant,
    category = category,
    timestamp = timestamp,
    type = TransactionType.fromText(transactionType),
    bank = bank,
    title = title,
    originalSms = originalSms,
    dedupeKey = dedupeKey,
    share = Share.fromText(share),
    myShare = myShareMinor?.let(Money::ofMinor),
    person = person,
    account = account,
    note = note,
    photoPath = photoPath,
    latitude = latitude,
    longitude = longitude,
  )

fun Expense.toEntity(): ExpenseEntity =
  ExpenseEntity(
    id = id,
    amountMinor = amount.minor,
    merchant = merchant,
    category = category,
    title = title,
    timestamp = timestamp,
    originalSms = originalSms,
    bank = bank,
    transactionType = type.name,
    dedupeKey = dedupeKey,
    share = share.name,
    myShareMinor = myShare?.minor,
    person = person,
    account = account,
    note = note,
    photoPath = photoPath,
    latitude = latitude,
    longitude = longitude,
  )
