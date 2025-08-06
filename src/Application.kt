package org.jetbrains.amper.ktor

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import io.ktor.http.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import org.jetbrains.exposed.dao.id.LongIdTable
import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.Transaction
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.experimental.newSuspendedTransaction
import org.jetbrains.exposed.sql.transactions.experimental.withSuspendTransaction
import org.jetbrains.exposed.sql.transactions.transaction
import org.jetbrains.exposed.sql.transactions.transactionManager

object MyTable : LongIdTable("my_table") {
	val name = varchar("name", 50)
}

suspend inline fun <T> Database.newSuspendedTransaction(noinline statement: suspend Transaction.() -> T) =
	transactionManager.currentOrNull()?.withSuspendTransaction(statement = statement) ?:
		let {
			println("Falling back to newSuspendedTransaction")
			newSuspendedTransaction(db = this, statement = statement)
		}

fun main(args: Array<String>) {
	val dataSource = HikariDataSource(HikariConfig().apply {
		jdbcUrl = "jdbc:postgresql://localhost:5032/app"
		username = "app"
		password = "app"
		driverClassName = "org.postgresql.Driver"
		maximumPoolSize = 10
		leakDetectionThreshold = 1000
	})

	val db = Database.connect(dataSource)

	transaction {
		SchemaUtils.create(MyTable)
	}

	embeddedServer(
		Netty,
		port = 8080,
		module = {
			routing {
				get("create") {
					db.newSuspendedTransaction {
                        MyTable.insert {
							it[name] = "Hello, World!"
                        }
					}
					call.respondText("Entry inserted.", status = HttpStatusCode.Created)
				}

				get("list") {
					db.newSuspendedTransaction {
						val entries = MyTable.selectAll().map {
                            it[MyTable.name]
                        }
                        call.respondText(entries.joinToString(", "))
					}
				}
			}
		}
	).start(wait = true)
}
