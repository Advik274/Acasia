package com.acasia.calls;
public class CallGateTest {
 private static int count;
 private static void check(boolean expected,boolean actual){if(expected!=actual)throw new AssertionError("case "+count);count++;}
 public static void main(String[] args){
  check(true,CallGate.allows(true,true,false,1,18000));
  check(false,CallGate.allows(false,true,false,1,18000));
  check(false,CallGate.allows(true,false,false,1,18000));
  check(false,CallGate.allows(true,true,true,1,18000));
  check(true,CallGate.allows(true,true,false,17999,18000));
  check(false,CallGate.allows(true,true,false,18000,18000));
  check(false,CallGate.allows(true,true,false,19000,18000));
  check(false,CallGate.allows(false,false,true,19000,18000));
  System.out.println(count+" call gate policy tests passed");
 }
}
