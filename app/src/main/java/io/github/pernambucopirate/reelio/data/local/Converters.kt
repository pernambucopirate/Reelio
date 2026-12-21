// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.pernambucopirate.reelio.data.local

import androidx.room.TypeConverter
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/**
 * Os serializadores ficam fora da classe e com tipo explícito: o KSP do Room roda antes do
 * plugin de serialização gerar NamedRef.serializer(), e um tipo inferido daqui vira "MissingType".
 */
private val converterJson: Json = Json { ignoreUnknownKeys = true; coerceInputValues = true }
private val namedRefsSerializer: KSerializer<List<NamedRef>> = ListSerializer(NamedRef.serializer())
private val namedCodesSerializer: KSerializer<List<NamedCode>> = ListSerializer(NamedCode.serializer())
private val personRefsSerializer: KSerializer<List<PersonRef>> = ListSerializer(PersonRef.serializer())

class Converters {

    @TypeConverter
    fun fromNamedRefs(value: List<NamedRef>): String = converterJson.encodeToString(namedRefsSerializer, value)

    @TypeConverter
    fun toNamedRefs(value: String): List<NamedRef> =
        runCatching { converterJson.decodeFromString(namedRefsSerializer, value) }.getOrDefault(emptyList())

    @TypeConverter
    fun fromNamedCodes(value: List<NamedCode>): String = converterJson.encodeToString(namedCodesSerializer, value)

    @TypeConverter
    fun toNamedCodes(value: String): List<NamedCode> =
        runCatching { converterJson.decodeFromString(namedCodesSerializer, value) }.getOrDefault(emptyList())

    @TypeConverter
    fun fromPersonRefs(value: List<PersonRef>): String = converterJson.encodeToString(personRefsSerializer, value)

    @TypeConverter
    fun toPersonRefs(value: String): List<PersonRef> =
        runCatching { converterJson.decodeFromString(personRefsSerializer, value) }.getOrDefault(emptyList())
}
