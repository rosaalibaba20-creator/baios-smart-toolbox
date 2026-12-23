package ir.baios.toolbox.suite

import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/** One separately reported JUnit case per implemented form, including XML. */
@RunWith(Parameterized::class)
class FormSampleTest(private val toolId:String,private val tool:SuiteTool) {
    companion object {
        @JvmStatic @Parameterized.Parameters(name="{0}")
        fun samples(): List<Array<Any>> = (formTools+extraFormTools+unitTools).map { arrayOf<Any>(it.id,it) }
    }
    @Test fun sampleComputes(){
        val result=tool.calculate(tool.fields.map{it.example})
        assertTrue(toolId,result.isNotBlank())
        tool.sampleExpected?.let{assertEquals(toolId,it,result)}
    }
}
