package com.vidi.support

import com.jayway.jsonpath.JsonPath
import org.springframework.mock.web.MockHttpServletResponse

// 한글 메시지가 깨지지 않도록 응답에 charset이 없어도 UTF-8로 읽는다.
fun MockHttpServletResponse.json(path: String): Any? = JsonPath.read<Any?>(getContentAsString(Charsets.UTF_8), path)
