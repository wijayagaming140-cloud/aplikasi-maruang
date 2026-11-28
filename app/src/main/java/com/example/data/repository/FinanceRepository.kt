package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.BudgetRecord
import com.example.data.model.DebtKind
import com.example.data.model.DebtRecord
import com.example.data.model.ReminderItemRecord
import com.example.data.model.ReminderKind
import com.example.data.model.SavingsGoalRecord
import com.example.data.model.SavingsIconKey
import com.example.data.model.TransactionRecord
import com.example.data.model.TxType
import com.example.data.model.WalletRecord
import com.example.data.model.WalletType
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FinanceRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireSignedInUid(expectedUserId: String): String {
    val uid = auth.currentUser?.uid
      ?: throw IllegalStateException("Kamu harus masuk dengan Google terlebih dahulu.")
    check(uid == expectedUserId) { "Sesi akun berubah; menolak akses lintas akun." }
    return uid
  }

  private fun userDoc(userId: String) = db.collection("users").document(userId)

  fun observeWallets(userId: String): Flow<List<WalletRecord>> {
    val path = "users/$userId/wallets"
    return userDoc(userId).collection("wallets")
      .snapshots()
      .map { snap ->
        snap.toObjects(WalletRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          .sortedBy { walletSortOrder(it.walletType) }
      }
      .catch { error ->
        logFlowError(error, OperationType.LIST, path, userId)
        throw error
      }
  }

  fun observeTransactions(userId: String): Flow<List<TransactionRecord>> {
    val path = "users/$userId/transactions"
    return userDoc(userId).collection("transactions")
      .snapshots()
      .map { snap ->
        snap.toObjects(TransactionRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          .sortedByDescending { it.occurredAtEpochMs }
      }
      .catch { error ->
        logFlowError(error, OperationType.LIST, path, userId)
        throw error
      }
  }

  fun observeSavingsGoals(userId: String): Flow<List<SavingsGoalRecord>> {
    val path = "users/$userId/savings_goals"
    return userDoc(userId).collection("savings_goals")
      .snapshots()
      .map { snap ->
        snap.toObjects(SavingsGoalRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          .sortedWith(compareBy<SavingsGoalRecord> { it.completed }.thenByDescending { it.createdAt?.seconds ?: 0L })
      }
      .catch { error ->
        logFlowError(error, OperationType.LIST, path, userId)
        throw error
      }
  }

  fun observeReminders(userId: String): Flow<List<ReminderItemRecord>> {
    val path = "users/$userId/reminders"
    return userDoc(userId).collection("reminders")
      .snapshots()
      .map { snap ->
        snap.toObjects(ReminderItemRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          .sortedWith(compareBy<ReminderItemRecord> { it.kind }.thenBy { it.dayOfMonth })
      }
      .catch { error ->
        logFlowError(error, OperationType.LIST, path, userId)
        throw error
      }
  }

  fun observeBudgets(userId: String): Flow<List<BudgetRecord>> {
    val path = "users/$userId/budgets"
    return userDoc(userId).collection("budgets")
      .snapshots()
      .map { snap ->
        snap.toObjects(BudgetRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          .sortedWith(compareBy<BudgetRecord> { !it.isTotalMonthlyBudget }.thenBy { it.category })
      }
      .catch { error ->
        logFlowError(error, OperationType.LIST, path, userId)
        throw error
      }
  }

  fun observeDebts(userId: String): Flow<List<DebtRecord>> {
    val path = "users/$userId/debts"
    return userDoc(userId).collection("debts")
      .snapshots()
      .map { snap ->
        snap.toObjects(DebtRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          .sortedWith(compareBy<DebtRecord> { it.settled }.thenByDescending { it.createdAt?.seconds ?: 0L })
      }
      .catch { error ->
        logFlowError(error, OperationType.LIST, path, userId)
        throw error
      }
  }

  private fun logFlowError(error: Throwable, op: OperationType, path: String, userId: String) {
    val firestoreError = generateSequence(error) { it.cause }
      .filterIsInstance<FirebaseFirestoreException>()
      .firstOrNull()
    if (firestoreError == null && error is CancellationException) return
    val toLog = firestoreError ?: (error as? Exception)
    if (toLog != null && auth.currentUser?.uid == userId) {
      handleFirestoreError(toLog, op, path)
    }
  }

  suspend fun ensureInitialUserSetup(userId: String): Result<Unit> {
    val basePath = "users/$userId"
    return try {
      val uid = requireSignedInUid(userId)
      val walletsSnap = userDoc(uid).collection("wallets").get().await()
      val remindersSnap = userDoc(uid).collection("reminders").get().await()

      val existingWalletIds = walletsSnap.documents.map { it.id }.toSet()
      val existingReminderIds = remindersSnap.documents.map { it.id }.toSet()

      val batch = db.batch()
      var hasWrites = false

      WalletType.entries.forEach { walletType ->
        if (walletType.id !in existingWalletIds) {
          val ref = userDoc(uid).collection("wallets").document(walletType.id)
          val payload = mapOf(
            "userId" to uid,
            "type" to walletType.id,
            "name" to walletType.defaultLabel,
            "balance" to 0L,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
          batch.set(ref, payload)
          hasWrites = true
        }
      }

      if ("daily_expense" !in existingReminderIds) {
        val ref = userDoc(uid).collection("reminders").document("daily_expense")
        batch.set(
          ref,
          mapOf(
            "userId" to uid,
            "kind" to ReminderKind.DAILY_EXPENSE.name,
            "title" to "Catat Pengeluaran Harian",
            "amount" to 0L,
            "walletId" to WalletType.CASH.id,
            "hour" to 20,
            "minute" to 0,
            "dayOfWeek" to 7,
            "dayOfMonth" to 1,
            "enabled" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        hasWrites = true
      }

      if ("weekly_savings" !in existingReminderIds) {
        val ref = userDoc(uid).collection("reminders").document("weekly_savings")
        batch.set(
          ref,
          mapOf(
            "userId" to uid,
            "kind" to ReminderKind.WEEKLY_SAVINGS.name,
            "title" to "Setor Target Tabungan Mingguan",
            "amount" to 0L,
            "walletId" to WalletType.DANA.id,
            "hour" to 9,
            "minute" to 0,
            "dayOfWeek" to 7,
            "dayOfMonth" to 1,
            "enabled" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        hasWrites = true
      }

      if (hasWrites) {
        batch.commit().await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, basePath)
      Result.failure(e)
    }
  }

  suspend fun addTransaction(
    userId: String,
    txType: TxType,
    amount: Long,
    walletType: WalletType,
    targetWalletType: WalletType?,
    category: String,
    note: String?,
    occurredAtEpochMs: Long,
  ): Result<Unit> {
    val colPath = "users/$userId/transactions"
    return try {
      val uid = requireSignedInUid(userId)
      require(amount in 1L..1_000_000_000L) { "Nominal transaksi harus di antara Rp 1 dan Rp 1.000.000.000." }
      val cleanCategory = category.trim().take(40)
      require(cleanCategory.isNotEmpty()) { "Kategori tidak boleh kosong." }
      val cleanNote = note?.trim()?.takeIf { it.isNotEmpty() }?.take(200)
      if (txType == TxType.TRANSFER) {
        require(targetWalletType != null && targetWalletType != walletType) {
          "Dompet tujuan transfer harus berbeda dari dompet sumber."
        }
      }

      val txRef = userDoc(uid).collection("transactions").document()
      val sourceWalletRef = userDoc(uid).collection("wallets").document(walletType.id)
      val targetWalletRef = if (txType == TxType.TRANSFER && targetWalletType != null) {
        userDoc(uid).collection("wallets").document(targetWalletType.id)
      } else {
        null
      }

      db.runTransaction { transaction ->
        val sourceSnap = transaction.get(sourceWalletRef)
        val targetSnap = targetWalletRef?.let { transaction.get(it) }

        val currentSourceBalance = sourceSnap.getLong("balance") ?: 0L
        val deltaSource = when (txType) {
          TxType.INCOME -> amount
          TxType.EXPENSE -> -amount
          TxType.TRANSFER -> -amount
        }
        val newSourceBalance = (currentSourceBalance + deltaSource).coerceIn(-100_000_000L, 10_000_000_000L)

        if (sourceSnap.exists()) {
          transaction.update(
            sourceWalletRef,
            mapOf("balance" to newSourceBalance, "updatedAt" to FieldValue.serverTimestamp()),
          )
        } else {
          transaction.set(
            sourceWalletRef,
            mapOf(
              "userId" to uid,
              "type" to walletType.id,
              "name" to walletType.defaultLabel,
              "balance" to newSourceBalance,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        }

        if (targetWalletRef != null && targetWalletType != null && targetSnap != null) {
          val currentTargetBalance = targetSnap.getLong("balance") ?: 0L
          val newTargetBalance = (currentTargetBalance + amount).coerceIn(-100_000_000L, 10_000_000_000L)
          if (targetSnap.exists()) {
            transaction.update(
              targetWalletRef,
              mapOf("balance" to newTargetBalance, "updatedAt" to FieldValue.serverTimestamp()),
            )
          } else {
            transaction.set(
              targetWalletRef,
              mapOf(
                "userId" to uid,
                "type" to targetWalletType.id,
                "name" to targetWalletType.defaultLabel,
                "balance" to newTargetBalance,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          }
        }

        val payload = buildMap<String, Any> {
          put("userId", uid)
          put("type", txType.name)
          put("amount", amount)
          put("walletId", walletType.id)
          if (txType == TxType.TRANSFER && targetWalletType != null) {
            put("targetWalletId", targetWalletType.id)
          }
          put("category", cleanCategory)
          if (cleanNote != null) put("note", cleanNote)
          put("occurredAtEpochMs", occurredAtEpochMs.coerceIn(0L, 4_102_444_800_000L))
          put("createdAt", FieldValue.serverTimestamp())
          put("updatedAt", FieldValue.serverTimestamp())
        }
        transaction.set(txRef, payload)
      }.await()

      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, colPath)
      Result.failure(e)
    }
  }

  suspend fun updateTransaction(
    userId: String,
    oldTx: TransactionRecord,
    txType: TxType,
    amount: Long,
    walletType: WalletType,
    targetWalletType: WalletType?,
    category: String,
    note: String?,
    occurredAtEpochMs: Long,
  ): Result<Unit> {
    val docPath = "users/$userId/transactions/${oldTx.id}"
    return try {
      val uid = requireSignedInUid(userId)
      require(oldTx.id.isNotBlank()) { "ID transaksi tidak valid." }
      require(amount in 1L..1_000_000_000L) { "Nominal transaksi harus di antara Rp 1 dan Rp 1.000.000.000." }
      val cleanCategory = category.trim().take(40)
      require(cleanCategory.isNotEmpty()) { "Kategori tidak boleh kosong." }
      val cleanNote = note?.trim()?.takeIf { it.isNotEmpty() }?.take(200)
      if (txType == TxType.TRANSFER) {
        require(targetWalletType != null && targetWalletType != walletType) {
          "Dompet tujuan transfer harus berbeda dari dompet sumber."
        }
      }

      val walletDeltas = mutableMapOf<WalletType, Long>()
      fun addDelta(w: WalletType, delta: Long) {
        walletDeltas[w] = (walletDeltas[w] ?: 0L) + delta
      }

      // Reverse old transaction
      when (oldTx.txType) {
        TxType.INCOME -> addDelta(oldTx.sourceWallet, -oldTx.amount)
        TxType.EXPENSE -> addDelta(oldTx.sourceWallet, oldTx.amount)
        TxType.TRANSFER -> {
          addDelta(oldTx.sourceWallet, oldTx.amount)
          oldTx.destinationWallet?.let { dest -> addDelta(dest, -oldTx.amount) }
        }
      }

      // Apply new transaction
      when (txType) {
        TxType.INCOME -> addDelta(walletType, amount)
        TxType.EXPENSE -> addDelta(walletType, -amount)
        TxType.TRANSFER -> {
          addDelta(walletType, -amount)
          targetWalletType?.let { dest -> addDelta(dest, amount) }
        }
      }

      val nonZeroDeltas = walletDeltas.filterValues { it != 0L }
      val txRef = userDoc(uid).collection("transactions").document(oldTx.id)

      db.runTransaction { transaction ->
        val txSnap = transaction.get(txRef)
        require(txSnap.exists()) { "Catatan transaksi tidak ditemukan." }

        val walletSnapshots = nonZeroDeltas.keys.associateWith { w ->
          transaction.get(userDoc(uid).collection("wallets").document(w.id))
        }

        nonZeroDeltas.forEach { (w, delta) ->
          val wRef = userDoc(uid).collection("wallets").document(w.id)
          val snap = walletSnapshots[w]
          val curBal = snap?.getLong("balance") ?: 0L
          val newBal = (curBal + delta).coerceIn(-100_000_000L, 10_000_000_000L)
          if (snap != null && snap.exists()) {
            transaction.update(
              wRef,
              mapOf("balance" to newBal, "updatedAt" to FieldValue.serverTimestamp()),
            )
          } else {
            transaction.set(
              wRef,
              mapOf(
                "userId" to uid,
                "type" to w.id,
                "name" to w.defaultLabel,
                "balance" to newBal,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          }
        }

        val updates = buildMap<String, Any> {
          put("type", txType.name)
          put("amount", amount)
          put("walletId", walletType.id)
          put(
            "targetWalletId",
            if (txType == TxType.TRANSFER && targetWalletType != null) targetWalletType.id
            else FieldValue.delete(),
          )
          put("category", cleanCategory)
          put("note", cleanNote ?: FieldValue.delete())
          put("occurredAtEpochMs", occurredAtEpochMs.coerceIn(0L, 4_102_444_800_000L))
          put("updatedAt", FieldValue.serverTimestamp())
        }
        transaction.update(txRef, updates)
      }.await()

      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteTransaction(userId: String, tx: TransactionRecord): Result<Unit> {
    val docPath = "users/$userId/transactions/${tx.id}"
    return try {
      val uid = requireSignedInUid(userId)
      require(tx.id.isNotBlank()) { "ID transaksi kosong." }

      val txRef = userDoc(uid).collection("transactions").document(tx.id)
      val sourceWalletRef = userDoc(uid).collection("wallets").document(tx.sourceWallet.id)
      val destWallet = tx.destinationWallet
      val targetWalletRef = if (tx.txType == TxType.TRANSFER && destWallet != null) {
        userDoc(uid).collection("wallets").document(destWallet.id)
      } else {
        null
      }

      db.runTransaction { transaction ->
        val txSnap = transaction.get(txRef)
        if (!txSnap.exists()) return@runTransaction

        val sourceSnap = transaction.get(sourceWalletRef)
        val targetSnap = targetWalletRef?.let { transaction.get(it) }

        if (sourceSnap.exists()) {
          val cur = sourceSnap.getLong("balance") ?: 0L
          val reverseDelta = when (tx.txType) {
            TxType.INCOME -> -tx.amount
            TxType.EXPENSE -> tx.amount
            TxType.TRANSFER -> tx.amount
          }
          transaction.update(
            sourceWalletRef,
            mapOf(
              "balance" to (cur + reverseDelta).coerceIn(-100_000_000L, 10_000_000_000L),
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        }

        if (targetWalletRef != null && targetSnap != null && targetSnap.exists()) {
          val curTarget = targetSnap.getLong("balance") ?: 0L
          transaction.update(
            targetWalletRef,
            mapOf(
              "balance" to (curTarget - tx.amount).coerceIn(-100_000_000L, 10_000_000_000L),
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        }

        transaction.delete(txRef)
      }.await()

      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateWalletInfo(
    userId: String,
    walletType: WalletType,
    newBalance: Long,
    accountNumber: String?,
    danaLink: String?,
  ): Result<Unit> {
    val docPath = "users/$userId/wallets/${walletType.id}"
    return try {
      val uid = requireSignedInUid(userId)
      require(newBalance in -100_000_000L..10_000_000_000L) {
        "Saldo dompet di luar batas yang valid."
      }
      val cleanAcc = (accountNumber ?: "").trim().take(40)
      val cleanLink = (danaLink ?: "").trim().take(200)

      val docRef = userDoc(uid).collection("wallets").document(walletType.id)
      val updates = buildMap<String, Any> {
        put("balance", newBalance)
        put("accountNumber", cleanAcc)
        put("danaLink", cleanLink)
        put("updatedAt", FieldValue.serverTimestamp())
      }
      docRef.update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun createSavingsGoal(
    userId: String,
    title: String,
    targetAmount: Long,
    weeklyTarget: Long,
    iconKey: SavingsIconKey,
    initialAmount: Long = 0L,
    targetDateEpochMs: Long? = null,
  ): Result<Unit> {
    val colPath = "users/$userId/savings_goals"
    return try {
      val uid = requireSignedInUid(userId)
      val cleanTitle = title.trim().take(60)
      require(cleanTitle.isNotEmpty()) { "Nama target tabungan wajib diisi." }
      require(targetAmount in 1L..10_000_000_000L) { "Target tabungan harus lebih dari Rp 0." }
      require(initialAmount in 0L..10_000_000_000L) { "Saldo terkumpul awal tidak valid." }
      require(weeklyTarget in 0L..1_000_000_000L) { "Target mingguan tidak valid." }
      if (targetDateEpochMs != null) {
        require(targetDateEpochMs in 0L..4_102_444_800_000L) { "Tanggal target tidak valid." }
      }

      val ref = userDoc(uid).collection("savings_goals").document()
      val payload = buildMap<String, Any> {
        put("userId", uid)
        put("title", cleanTitle)
        put("targetAmount", targetAmount)
        put("currentAmount", initialAmount)
        put("weeklyTarget", weeklyTarget)
        if (targetDateEpochMs != null) {
          put("targetDateEpochMs", targetDateEpochMs)
        }
        put("iconKey", iconKey.name)
        put("completed", initialAmount >= targetAmount)
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
      }
      ref.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, colPath)
      Result.failure(e)
    }
  }

  suspend fun updateSavingsGoalTargetDate(
    userId: String,
    goalId: String,
    targetDateEpochMs: Long?,
  ): Result<Unit> {
    val docPath = "users/$userId/savings_goals/$goalId"
    return try {
      val uid = requireSignedInUid(userId)
      require(goalId.isNotBlank()) { "ID target tabungan kosong." }
      if (targetDateEpochMs != null) {
        require(targetDateEpochMs in 0L..4_102_444_800_000L) { "Tanggal target tidak valid." }
      }
      val updates = mapOf<String, Any>(
        "targetDateEpochMs" to (targetDateEpochMs ?: FieldValue.delete()),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      userDoc(uid).collection("savings_goals").document(goalId).update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun depositToSavingsGoal(
    userId: String,
    goal: SavingsGoalRecord,
    amount: Long,
    sourceWallet: WalletType,
    nowEpochMs: Long,
  ): Result<Unit> {
    val docPath = "users/$userId/savings_goals/${goal.id}"
    return try {
      val uid = requireSignedInUid(userId)
      require(goal.id.isNotBlank()) { "Target tabungan tidak valid." }
      require(amount in 1L..1_000_000_000L) { "Nominal setoran harus lebih dari Rp 0." }

      val goalRef = userDoc(uid).collection("savings_goals").document(goal.id)
      val walletRef = userDoc(uid).collection("wallets").document(sourceWallet.id)
      val txRef = userDoc(uid).collection("transactions").document()

      db.runTransaction { transaction ->
        val goalSnap = transaction.get(goalRef)
        require(goalSnap.exists()) { "Target tabungan tidak ditemukan." }
        val walletSnap = transaction.get(walletRef)

        val currentSaved = goalSnap.getLong("currentAmount") ?: 0L
        val target = goalSnap.getLong("targetAmount") ?: goal.targetAmount
        val newSaved = (currentSaved + amount).coerceIn(0L, 10_000_000_000L)
        val nowCompleted = newSaved >= target

        if (walletSnap.exists()) {
          val curWalletBal = walletSnap.getLong("balance") ?: 0L
          transaction.update(
            walletRef,
            mapOf(
              "balance" to (curWalletBal - amount).coerceIn(-100_000_000L, 10_000_000_000L),
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        }

        transaction.update(
          goalRef,
          mapOf(
            "currentAmount" to newSaved,
            "completed" to nowCompleted,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )

        transaction.set(
          txRef,
          mapOf(
            "userId" to uid,
            "type" to TxType.EXPENSE.name,
            "amount" to amount,
            "walletId" to sourceWallet.id,
            "category" to "Tabungan",
            "note" to "Setor ke ${goal.title}".take(200),
            "occurredAtEpochMs" to nowEpochMs.coerceIn(0L, 4_102_444_800_000L),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }.await()

      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteSavingsGoal(userId: String, goalId: String): Result<Unit> {
    val docPath = "users/$userId/savings_goals/$goalId"
    return try {
      val uid = requireSignedInUid(userId)
      require(goalId.isNotBlank()) { "ID target tabungan kosong." }
      userDoc(uid).collection("savings_goals").document(goalId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateRoutineReminder(
    userId: String,
    reminderId: String,
    enabled: Boolean,
    hour: Int,
    minute: Int,
    dayOfWeek: Int,
  ): Result<Unit> {
    val docPath = "users/$userId/reminders/$reminderId"
    return try {
      val uid = requireSignedInUid(userId)
      require(reminderId.isNotBlank())
      userDoc(uid).collection("reminders").document(reminderId)
        .update(
          mapOf(
            "enabled" to enabled,
            "hour" to hour.coerceIn(0, 23),
            "minute" to minute.coerceIn(0, 59),
            "dayOfWeek" to dayOfWeek.coerceIn(1, 7),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun createKosBill(
    userId: String,
    title: String,
    amount: Long,
    walletType: WalletType,
    dayOfMonth: Int,
  ): Result<Unit> {
    val colPath = "users/$userId/reminders"
    return try {
      val uid = requireSignedInUid(userId)
      val cleanTitle = title.trim().take(80)
      require(cleanTitle.isNotEmpty()) { "Nama tagihan wajib diisi." }
      require(amount in 1L..1_000_000_000L) { "Nominal tagihan harus lebih dari Rp 0." }

      val ref = userDoc(uid).collection("reminders").document()
      ref.set(
        mapOf(
          "userId" to uid,
          "kind" to ReminderKind.KOS_BILL.name,
          "title" to cleanTitle,
          "amount" to amount,
          "walletId" to walletType.id,
          "hour" to 9,
          "minute" to 0,
          "dayOfWeek" to 1,
          "dayOfMonth" to dayOfMonth.coerceIn(1, 31),
          "enabled" to true,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, colPath)
      Result.failure(e)
    }
  }

  suspend fun toggleReminderEnabled(userId: String, reminderId: String, enabled: Boolean): Result<Unit> {
    val docPath = "users/$userId/reminders/$reminderId"
    return try {
      val uid = requireSignedInUid(userId)
      userDoc(uid).collection("reminders").document(reminderId)
        .update(
          mapOf(
            "enabled" to enabled,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun markKosBillPaid(
    userId: String,
    bill: ReminderItemRecord,
    periodKey: String,
    nowEpochMs: Long,
  ): Result<Unit> {
    val docPath = "users/$userId/reminders/${bill.id}"
    return try {
      val uid = requireSignedInUid(userId)
      require(bill.id.isNotBlank())
      require(bill.amount > 0L) { "Nominal tagihan harus lebih dari Rp 0." }

      val billRef = userDoc(uid).collection("reminders").document(bill.id)
      val walletRef = userDoc(uid).collection("wallets").document(bill.preferredWallet.id)
      val txRef = userDoc(uid).collection("transactions").document()

      db.runTransaction { transaction ->
        val billSnap = transaction.get(billRef)
        require(billSnap.exists()) { "Tagihan kos tidak ditemukan." }
        val walletSnap = transaction.get(walletRef)

        if (walletSnap.exists()) {
          val curBalance = walletSnap.getLong("balance") ?: 0L
          transaction.update(
            walletRef,
            mapOf(
              "balance" to (curBalance - bill.amount).coerceIn(-100_000_000L, 10_000_000_000L),
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        }

        transaction.update(
          billRef,
          mapOf(
            "lastPaidPeriod" to periodKey.take(16),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )

        transaction.set(
          txRef,
          mapOf(
            "userId" to uid,
            "type" to TxType.EXPENSE.name,
            "amount" to bill.amount,
            "walletId" to bill.preferredWallet.id,
            "category" to "Kos & Tagihan",
            "note" to "Bayar ${bill.title} ($periodKey)".take(200),
            "occurredAtEpochMs" to nowEpochMs.coerceIn(0L, 4_102_444_800_000L),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }.await()

      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteReminder(userId: String, reminderId: String): Result<Unit> {
    val docPath = "users/$userId/reminders/$reminderId"
    return try {
      val uid = requireSignedInUid(userId)
      require(reminderId.isNotBlank())
      userDoc(uid).collection("reminders").document(reminderId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  suspend fun upsertBudget(
    userId: String,
    category: String,
    limitAmount: Long,
  ): Result<Unit> {
    val cleanCategory = category.trim().take(40)
    val docId = BudgetRecord.docIdForCategory(cleanCategory)
    val docPath = "users/$userId/budgets/$docId"
    return try {
      val uid = requireSignedInUid(userId)
      require(cleanCategory.isNotEmpty()) { "Kategori budget tidak valid." }
      require(limitAmount in 1L..10_000_000_000L) { "Batas budget harus lebih dari Rp 0." }

      val docRef = userDoc(uid).collection("budgets").document(docId)
      val existing = docRef.get().await()
      if (existing.exists()) {
        docRef.update(
          mapOf(
            "category" to cleanCategory,
            "limitAmount" to limitAmount,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      } else {
        docRef.set(
          mapOf(
            "userId" to uid,
            "category" to cleanCategory,
            "limitAmount" to limitAmount,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteBudget(userId: String, budgetId: String): Result<Unit> {
    val docPath = "users/$userId/budgets/$budgetId"
    return try {
      val uid = requireSignedInUid(userId)
      require(budgetId.isNotBlank()) { "ID budget kosong." }
      userDoc(uid).collection("budgets").document(budgetId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  suspend fun createDebt(
    userId: String,
    kind: DebtKind,
    personName: String,
    title: String,
    amount: Long,
    walletType: WalletType,
    dueDateEpochMs: Long? = null,
  ): Result<Unit> {
    val colPath = "users/$userId/debts"
    return try {
      val uid = requireSignedInUid(userId)
      val cleanPerson = personName.trim().take(60)
      val cleanTitle = title.trim().take(80)
      require(cleanPerson.isNotEmpty()) { "Nama teman wajib diisi." }
      require(cleanTitle.isNotEmpty()) { "Keterangan patungan/utang wajib diisi." }
      require(amount in 1L..1_000_000_000L) { "Nominal harus lebih dari Rp 0." }
      if (dueDateEpochMs != null) {
        require(dueDateEpochMs in 0L..4_102_444_800_000L) { "Tanggal jatuh tempo tidak valid." }
      }

      val ref = userDoc(uid).collection("debts").document()
      val payload = buildMap<String, Any> {
        put("userId", uid)
        put("kind", kind.name)
        put("personName", cleanPerson)
        put("title", cleanTitle)
        put("amount", amount)
        put("walletId", walletType.id)
        if (dueDateEpochMs != null) {
          put("dueDateEpochMs", dueDateEpochMs)
        }
        put("settled", false)
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
      }
      ref.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, colPath)
      Result.failure(e)
    }
  }

  suspend fun markDebtSettled(
    userId: String,
    debt: DebtRecord,
    affectWalletAndTx: Boolean,
    nowEpochMs: Long,
  ): Result<Unit> {
    val docPath = "users/$userId/debts/${debt.id}"
    return try {
      val uid = requireSignedInUid(userId)
      require(debt.id.isNotBlank()) { "ID catatan tidak valid." }

      val debtRef = userDoc(uid).collection("debts").document(debt.id)
      val walletRef = userDoc(uid).collection("wallets").document(debt.walletType.id)
      val txRef = userDoc(uid).collection("transactions").document()

      db.runTransaction { transaction ->
        val debtSnap = transaction.get(debtRef)
        require(debtSnap.exists()) { "Catatan patungan/utang tidak ditemukan." }
        val walletSnap = if (affectWalletAndTx) transaction.get(walletRef) else null

        if (affectWalletAndTx && walletSnap != null) {
          val curBal = walletSnap.getLong("balance") ?: 0L
          val delta = if (debt.debtKind == DebtKind.PIUTANG) debt.amount else -debt.amount
          val newBal = (curBal + delta).coerceIn(-100_000_000L, 10_000_000_000L)
          if (walletSnap.exists()) {
            transaction.update(
              walletRef,
              mapOf("balance" to newBal, "updatedAt" to FieldValue.serverTimestamp()),
            )
          } else {
            transaction.set(
              walletRef,
              mapOf(
                "userId" to uid,
                "type" to debt.walletType.id,
                "name" to debt.walletType.defaultLabel,
                "balance" to newBal,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          }

          val txType = if (debt.debtKind == DebtKind.PIUTANG) TxType.INCOME else TxType.EXPENSE
          val txCategory = if (debt.debtKind == DebtKind.PIUTANG) "Patungan & Piutang" else "Bayar Utang"
          val txNote = if (debt.debtKind == DebtKind.PIUTANG) {
            "Lunas dari ${debt.personName}: ${debt.title}"
          } else {
            "Bayar ke ${debt.personName}: ${debt.title}"
          }.take(200)

          transaction.set(
            txRef,
            mapOf(
              "userId" to uid,
              "type" to txType.name,
              "amount" to debt.amount,
              "walletId" to debt.walletType.id,
              "category" to txCategory,
              "note" to txNote,
              "occurredAtEpochMs" to nowEpochMs.coerceIn(0L, 4_102_444_800_000L),
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        }

        transaction.update(
          debtRef,
          mapOf(
            "settled" to true,
            "settledAtEpochMs" to nowEpochMs.coerceIn(0L, 4_102_444_800_000L),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }.await()

      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteDebt(userId: String, debtId: String): Result<Unit> {
    val docPath = "users/$userId/debts/$debtId"
    return try {
      val uid = requireSignedInUid(userId)
      require(debtId.isNotBlank()) { "ID catatan kosong." }
      userDoc(uid).collection("debts").document(debtId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  private fun walletSortOrder(type: WalletType): Int = when (type) {
    WalletType.CASH -> 0
    WalletType.DANA -> 1
    WalletType.BANK -> 2
  }
}
