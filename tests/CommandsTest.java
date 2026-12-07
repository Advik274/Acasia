import com.acasia.calls.Commands;
public class CommandsTest {
 static void check(String expected,String actual){if(!expected.equals(actual))throw new AssertionError(expected+" != "+actual);}
 public static void main(String[] args){check("ANSWER",Commands.parse("  PICK UP!  "));check("ANSWER",Commands.parse("फोन उठाओ"));check("DECLINE",Commands.parse("call kaat do"));check("SPEAKER",Commands.parse("स्पीकर पे डाल"));check("SILENCE",Commands.parse("चुप कर"));check("NONE",Commands.parse("don't answer"));check("NONE",Commands.parse(null));check("NONE",Commands.parse("answer decline"));check("NONE",Commands.parse("yes",new String[]{"yes","yes","speaker","silence"}));check("ANSWER",Commands.parse("hello",new String[]{"hello","no","speaker","silence"}));System.out.println("10 command tests passed");}
}
