package com.expenseinterceptor.data.sms

import android.content.Context
import android.provider.Telephony
import com.expenseinterceptor.domain.model.DateRange
import com.expenseinterceptor.domain.port.RawSms
import com.expenseinterceptor.domain.port.SmsInbox
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Reads the system SMS inbox through the content provider. Requires READ_SMS. */
class ContentResolverSmsInbox
@Inject
constructor(@ApplicationContext private val context: Context) : SmsInbox {

  override suspend fun read(range: DateRange): List<RawSms> =
    withContext(Dispatchers.IO) {
      val messages = mutableListOf<RawSms>()
      val cursor =
        context.contentResolver.query(
          Telephony.Sms.Inbox.CONTENT_URI,
          arrayOf(
            Telephony.Sms.ADDRESS,
            Telephony.Sms.DATE,
            Telephony.Sms.DATE_SENT,
            Telephony.Sms.BODY,
          ),
          "${Telephony.Sms.DATE} >= ? AND ${Telephony.Sms.DATE} < ?",
          arrayOf(range.startMillis.toString(), range.endExclusiveMillis.toString()),
          "${Telephony.Sms.DATE} DESC",
        )
      cursor?.use {
        val address = it.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
        val date = it.getColumnIndexOrThrow(Telephony.Sms.DATE)
        val sent = it.getColumnIndex(Telephony.Sms.DATE_SENT)
        val body = it.getColumnIndexOrThrow(Telephony.Sms.BODY)
        while (it.moveToNext()) {
          val sender = it.getString(address) ?: continue
          val text = it.getString(body) ?: continue
          // The live receiver sees the send time, so use it too or a late SMS gets a second key.
          val sentAt = if (sent >= 0) it.getLong(sent) else 0
          messages += RawSms(sender, text, if (sentAt > 0) sentAt else it.getLong(date))
        }
      }
      messages
    }
}
