package dev.rogerbertan.shapeless_shop

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.data.mongodb.MongoDatabaseFactory
import org.springframework.data.mongodb.MongoTransactionManager
import org.springframework.resilience.annotation.EnableResilientMethods

@Configuration
@EnableResilientMethods
class MongoConfig {

    @Bean
    fun transactionManager(databaseFactory: MongoDatabaseFactory) = MongoTransactionManager(databaseFactory)
}
