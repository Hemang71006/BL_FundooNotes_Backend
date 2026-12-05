import re
p='src/test/java/com/fundoonotes/repository/UserRepositoryTest.java'
s=open(p).read()
old='        assertFalse(userRepository.existsByEmail("unknown@example.com"));\n    // Tests that the repository'
new='        assertFalse(userRepository.existsByEmail("unknown@example.com"));\n    }\n\n    // Tests that the repository'
s=s.replace(old,new)
open(p,'w').write(s)
print("done")
