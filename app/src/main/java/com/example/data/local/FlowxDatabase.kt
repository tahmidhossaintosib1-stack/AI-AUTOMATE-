package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.example.data.model.AppNotification
import com.example.data.model.AutomationWorkflow
import com.example.data.model.ExecutionRecord
import com.example.data.model.ScheduledPost
import com.example.data.model.SocialIntegration
import com.example.data.model.WorkflowEdge
import com.example.data.model.WorkflowNode
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

class FlowxTypeConverters {
    @TypeConverter
    fun fromStringList(list: List<String>): String {
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        return arr.toString()
    }

    @TypeConverter
    fun toStringList(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()
        val arr = JSONArray(raw)
        return (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }
    }

    @TypeConverter
    fun fromWorkflowNodes(nodes: List<WorkflowNode>): String {
        val arr = JSONArray()
        nodes.forEach { n ->
            arr.put(
                JSONObject().apply {
                    put("nodeId", n.nodeId)
                    put("type", n.type)
                    put("title", n.title)
                    put("subtitle", n.subtitle)
                    put("x", n.x)
                    put("y", n.y)
                    put("enabled", n.enabled)
                    put("status", n.status)
                    put("configTarget", n.configTarget)
                    put("configDetail", n.configDetail)
                    put("delayMinutes", n.delayMinutes)
                }
            )
        }
        return arr.toString()
    }

    @TypeConverter
    fun toWorkflowNodes(raw: String): List<WorkflowNode> {
        if (raw.isBlank()) return emptyList()
        val arr = JSONArray(raw)
        return (0 until arr.length()).map { idx ->
            val obj = arr.getJSONObject(idx)
            WorkflowNode(
                nodeId = obj.optString("nodeId"),
                type = obj.optString("type"),
                title = obj.optString("title"),
                subtitle = obj.optString("subtitle"),
                x = obj.optDouble("x", 0.5),
                y = obj.optDouble("y", 0.2),
                enabled = obj.optBoolean("enabled", true),
                status = obj.optString("status", "IDLE"),
                configTarget = obj.optString("configTarget"),
                configDetail = obj.optString("configDetail"),
                delayMinutes = obj.optLong("delayMinutes", 15L)
            )
        }
    }

    @TypeConverter
    fun fromWorkflowEdges(edges: List<WorkflowEdge>): String {
        val arr = JSONArray()
        edges.forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("fromId", e.fromId)
                    put("toId", e.toId)
                    put("label", e.label)
                }
            )
        }
        return arr.toString()
    }

    @TypeConverter
    fun toWorkflowEdges(raw: String): List<WorkflowEdge> {
        if (raw.isBlank()) return emptyList()
        val arr = JSONArray(raw)
        return (0 until arr.length()).map { idx ->
            val obj = arr.getJSONObject(idx)
            WorkflowEdge(
                fromId = obj.optString("fromId"),
                toId = obj.optString("toId"),
                label = obj.optString("label")
            )
        }
    }
}

@Dao
interface IntegrationDao {
    @Query("SELECT * FROM integrations")
    fun observeAll(): Flow<List<SocialIntegration>>

    @Query("SELECT COUNT(*) FROM integrations")
    suspend fun count(): Int

    @Query("SELECT * FROM integrations WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): SocialIntegration?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: SocialIntegration)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<SocialIntegration>)
}

@Dao
interface PostDao {
    @Query("SELECT * FROM posts ORDER BY scheduledEpochMs DESC")
    fun observeAll(): Flow<List<ScheduledPost>>

    @Query("SELECT * FROM posts WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ScheduledPost?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: ScheduledPost)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<ScheduledPost>)

    @Query("DELETE FROM posts WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface WorkflowDao {
    @Query("SELECT * FROM workflows ORDER BY updatedAtMillis DESC")
    fun observeAll(): Flow<List<AutomationWorkflow>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: AutomationWorkflow)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<AutomationWorkflow>)

    @Query("DELETE FROM workflows WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface ExecutionDao {
    @Query("SELECT * FROM executions ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<ExecutionRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: ExecutionRecord)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<ExecutionRecord>)
}

@Dao
interface NotificationDao {
    @Query("SELECT * FROM notifications ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<AppNotification>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: AppNotification)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<AppNotification>)

    @Query("UPDATE notifications SET readFlag = 1, updatedAtMillis = :now WHERE id = :id")
    suspend fun markRead(id: String, now: Long)
}

@Database(
    entities = [
        SocialIntegration::class,
        ScheduledPost::class,
        AutomationWorkflow::class,
        ExecutionRecord::class,
        AppNotification::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(FlowxTypeConverters::class)
abstract class FlowxDatabase : RoomDatabase() {
    abstract fun integrationDao(): IntegrationDao
    abstract fun postDao(): PostDao
    abstract fun workflowDao(): WorkflowDao
    abstract fun executionDao(): ExecutionDao
    abstract fun notificationDao(): NotificationDao

    companion object {
        @Volatile
        private var INSTANCE: FlowxDatabase? = null

        fun getInstance(context: Context): FlowxDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FlowxDatabase::class.java,
                    "flowx_automate.db"
                ).build().also { INSTANCE = it }
            }
    }
}
