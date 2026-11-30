package pl.chodan.model.notifications.database

import org.jetbrains.exposed.sql.Table
import org.jetbrains.exposed.sql.javatime.CurrentDateTime
import org.jetbrains.exposed.sql.javatime.datetime
import pl.chodan.model.notifications.dto.DevicePlatform

object PushDevice : Table("flat.push_device") {
    val id = integer("id").autoIncrement()
    val userSubject = varchar("user_subject", 255).index("push_device_user_subject")
    val token = varchar("token", 4096).uniqueIndex("push_device_token_unique")
    val platform = customEnumeration(
        name = "platform",
        sql = "VARCHAR(255)",
        fromDb = { value -> DevicePlatform.valueOf(value as String) },
        toDb = { value -> value.name }
    )
    val createdAt = datetime("created_at").defaultExpression(CurrentDateTime)
    val updatedAt = datetime("updated_at").defaultExpression(CurrentDateTime)
    override val primaryKey = PrimaryKey(id)
}
