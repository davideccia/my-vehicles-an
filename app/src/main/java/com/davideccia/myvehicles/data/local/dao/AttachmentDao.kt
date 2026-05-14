package com.davideccia.myvehicles.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.davideccia.myvehicles.data.Attachment
import kotlinx.coroutines.flow.Flow

@Dao
interface AttachmentDao {
    @Query("SELECT * FROM attachments WHERE owner_type = :type AND owner_id = :id ORDER BY collection, created_at ASC")
    fun observeByOwner(type: String, id: String): Flow<List<Attachment>>

    @Query("SELECT * FROM attachments WHERE owner_type = :type AND owner_id = :id AND collection = :collection ORDER BY created_at ASC")
    suspend fun listByCollection(type: String, id: String, collection: String): List<Attachment>

    @Query("SELECT * FROM attachments WHERE owner_type = :type AND owner_id = :id")
    suspend fun listByOwner(type: String, id: String): List<Attachment>

    @Query("SELECT * FROM attachments WHERE owner_type = :type")
    suspend fun listByType(type: String): List<Attachment>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(item: Attachment)

    @Delete
    suspend fun delete(item: Attachment)

    @Query("DELETE FROM attachments WHERE owner_type = :type AND owner_id = :id")
    suspend fun deleteByOwner(type: String, id: String)

    @Query("DELETE FROM attachments WHERE owner_type = :type")
    suspend fun deleteByType(type: String)
}
