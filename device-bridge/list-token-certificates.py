"""Count public certificates on a verified PKCS#11 library; never C_Login."""
import ctypes as c
from pathlib import Path
import sys

if len(sys.argv)!=2:
    raise SystemExit("Usage: list-token-certificates.py <verified vendor PKCS#11 library>")
libpath=Path(sys.argv[1]).resolve(strict=True)
if not libpath.is_file():
    raise SystemExit("Expected the vendor shared library.")
lib=c.CDLL(str(libpath))
U=c.c_ulong
B=c.c_ubyte
P=c.c_void_p

class Attr(c.Structure):
    _fields_=[("type",U),("pValue",P),("ulValueLen",U)]

def api(name,*args):
    f=getattr(lib,name)
    f.restype=U
    f.argtypes=list(args)
    return f

def checked(rc,operation):
    if rc:
        raise RuntimeError(f"{operation}: PKCS#11 status 0x{rc:08x}")

initialize=api("C_Initialize",P)
finalize=api("C_Finalize",P)
get_slots=api("C_GetSlotList",B,c.POINTER(U),c.POINTER(U))
open_session=api("C_OpenSession",U,U,P,P,c.POINTER(U))
close_session=api("C_CloseSession",U)
find_init=api("C_FindObjectsInit",U,c.POINTER(Attr),U)
find=api("C_FindObjects",U,c.POINTER(U),U,c.POINTER(U))
find_final=api("C_FindObjectsFinal",U)
checked(initialize(None),"Initialize")
try:
    size=U()
    checked(get_slots(1,None,c.byref(size)),"Count tokens")
    if size.value>128:
        raise RuntimeError("Unexpected token count")
    slots=(U*size.value)()
    if size.value:
        checked(get_slots(1,slots,c.byref(size)),"List tokens")
    print(f"Takılı token: {size.value}")
    for n,slot in enumerate(slots[:size.value],1):
        session=U()
        checked(open_session(slot,4,None,None,c.byref(session)),"Open read-only session")
        try:
            obj_class=U(1)  # CKO_CERTIFICATE
            search=Attr(0,c.cast(c.byref(obj_class),P),c.sizeof(U))  # CKA_CLASS
            checked(find_init(session,c.byref(search),1),"Find public certificates")
            try:
                count=0
                while True:
                    matches=(U*16)()
                    found=U()
                    checked(find(session,matches,len(matches),c.byref(found)),"List public certificates")
                    if not found.value: break
                    count+=found.value
                    if count>128: raise RuntimeError("Unexpected public certificate count")
                print(f"Token {n}, PIN’siz görünen sertifika: {count}")
            finally:
                find_final(session)
        finally:
            close_session(session)
finally:
    finalize(None)
