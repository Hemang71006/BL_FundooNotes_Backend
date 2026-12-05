p='src/test/java/com/fundoonotes/controller/UserControllerTest.java'
s=open(p).read()
old='                .andExpect(status().isBadRequest());\n    // Tests that a blank email is rejected.'
new='                .andExpect(status().isBadRequest());\n    }\n\n    // Tests that a blank email is rejected.'
s=s.replace(old,new,1)
open(p,'w').write(s)
print("done")
