package com.expenseinterceptor.di

import com.expenseinterceptor.data.backup.AndroidBackupScheduler
import com.expenseinterceptor.data.backup.ContentResolverBackupSink
import com.expenseinterceptor.data.backup.SharedPrefsBackupSettings
import com.expenseinterceptor.data.location.AndroidLocationProvider
import com.expenseinterceptor.data.receipts.AndroidReceiptFiles
import com.expenseinterceptor.data.repository.RoomExpenseRepository
import com.expenseinterceptor.data.settings.SharedPrefsAppSettings
import com.expenseinterceptor.data.settings.SharedPrefsSenderSettings
import com.expenseinterceptor.data.sms.ContentResolverSmsInbox
import com.expenseinterceptor.data.transfer.AndroidExportFileStore
import com.expenseinterceptor.data.transfer.AndroidPdfReportWriter
import com.expenseinterceptor.data.transfer.ContentResolverImportSource
import com.expenseinterceptor.data.transfer.ImportSource
import com.expenseinterceptor.domain.port.AppSettings
import com.expenseinterceptor.domain.port.AutoSave
import com.expenseinterceptor.domain.port.BackupScheduler
import com.expenseinterceptor.domain.port.BackupSettings
import com.expenseinterceptor.domain.port.BackupSink
import com.expenseinterceptor.domain.port.ExpenseNotifier
import com.expenseinterceptor.domain.port.ExportFileStore
import com.expenseinterceptor.domain.port.LocationProvider
import com.expenseinterceptor.domain.port.PdfReportWriter
import com.expenseinterceptor.domain.port.ReceiptFiles
import com.expenseinterceptor.domain.port.SenderSettings
import com.expenseinterceptor.domain.port.SmsInbox
import com.expenseinterceptor.domain.repository.ExpenseRepository
import com.expenseinterceptor.domain.usecase.AutoSaveTrusted
import com.expenseinterceptor.notification.AndroidExpenseNotifier
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Binds each port in the domain layer to its Android implementation. */
@Module
@InstallIn(SingletonComponent::class)
abstract class BindingsModule {
  @Binds abstract fun expenses(impl: RoomExpenseRepository): ExpenseRepository

  @Binds @Singleton abstract fun senders(impl: SharedPrefsSenderSettings): SenderSettings

  @Binds @Singleton abstract fun appSettings(impl: SharedPrefsAppSettings): AppSettings

  @Binds abstract fun location(impl: AndroidLocationProvider): LocationProvider

  @Binds abstract fun autoSave(impl: AutoSaveTrusted): AutoSave

  @Binds abstract fun smsInbox(impl: ContentResolverSmsInbox): SmsInbox

  @Binds abstract fun notifier(impl: AndroidExpenseNotifier): ExpenseNotifier

  @Binds abstract fun exportStore(impl: AndroidExportFileStore): ExportFileStore

  @Binds abstract fun pdf(impl: AndroidPdfReportWriter): PdfReportWriter

  @Binds abstract fun importSource(impl: ContentResolverImportSource): ImportSource

  @Binds @Singleton abstract fun backupSettings(impl: SharedPrefsBackupSettings): BackupSettings

  @Binds abstract fun backupSink(impl: ContentResolverBackupSink): BackupSink

  @Binds abstract fun receiptFiles(impl: AndroidReceiptFiles): ReceiptFiles

  @Binds abstract fun backupScheduler(impl: AndroidBackupScheduler): BackupScheduler
}
