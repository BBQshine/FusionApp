package net.fusionapp.core.util;

import android.text.TextUtils;

/* compiled from: ScriptBuilder.java */
/* loaded from: classes2.dex */
public class j {
    public static String a(String str) {
        if (TextUtils.isEmpty(str) || str.trim().equals("")) {
            return null;
        }
        return String.format("(function () {\n  function _____blockElements() {\n    try {\n      const eleCollectionStr = \"%s\";\n      for (var selector of eleCollectionStr.split(\",\")) {\n        if (selector == \"\")\n          break;\n        for (var ele of document.querySelectorAll(selector)) {\n          if (ele === undefined)\n            break;\n          ele.remove()\n        }\n      }\n    } catch (_) { console.error(\"Fatal: 元素屏蔽脚本出现问题 (blockElementFunc):\", _) }\n  }\n  try {\n    window.onload = _____blockElements();\n    _____blockElements();\n    var MutationObserver = window.MutationObserver || window.WebKitMutationObserver;\n    var observer = new MutationObserver(function (records, instance) {\n      _____blockElements();\n    });\n    window.____isInject === undefined && observer.observe(document, {\n      childList: true,\n      subtree: true,\n      attributes: false,\n      attributeOldValue: false,\n      characterData: false\n    });\n    window.____isInject = 0;\n  } catch (_) { console.error(\"Fatal: 元素屏蔽脚本出现问题:\", _) }\n})()", str);
    }

    public static String b(String str, String str2) {
        String format = String.format("__injectFlag_%1$s__", str);
        return "try{(function(){if(window." + format + "){console.log('" + format + " has been injected');return;}window." + format + "=true;" + str2 + "}())}catch(e){console.warn(e)}";
    }
}
