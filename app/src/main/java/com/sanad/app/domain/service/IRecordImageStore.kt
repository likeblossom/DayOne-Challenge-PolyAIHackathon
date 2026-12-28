package com.sanad.app.domain.service

interface IRecordImageStore {
    suspend fun save(recordId: String, sourceUris: List<String>): List<String>
    suspend fun remove(references: List<String>)
}

object UnavailableRecordImageStore: IRecordImageStore {
    override suspend fun save(recordId: String, sourceUris: List<String>): List<String> {
        require(sourceUris.isEmpty()) { "Image storage is unavailable" }; return emptyList()
    }
    override suspend fun remove(references: List<String>) { }
}
