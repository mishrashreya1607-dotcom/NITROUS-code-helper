import java.util.*;
class Check {
 private static void require(boolean passed) {
  if (!passed) throw new AssertionError();
 }
 public static void main(String[] args) {
  var topics = CPCompass.TOPICS;
  require(CPCompass.detectGaps(Map.of(), topics).isEmpty());
  require(CPCompass.detectGaps(Map.of("arrays",0,"sorting",70),topics).isEmpty());
  var s = new HashMap<>(Map.of("binary-search",0,"sorting",70,"arrays",20));
  require(CPCompass.detectGaps(s,topics).get(0).weakPrerequisiteIds().equals(List.of("arrays")));
  for(Integer v : new Integer[]{-1,101,null}){
   s.put("sorting",v);
   var g=CPCompass.detectGaps(s,topics).get(0);
   require(g.unassessedPrerequisiteIds().equals(List.of("sorting")));
   require(g.weakPrerequisiteIds().equals(List.of("arrays")));
  }
  var cycle=List.of(new CPCompass.Topic("a","A",List.of("b","b","bad")),new CPCompass.Topic("b","B",List.of("a")));
  var gaps=CPCompass.detectGaps(Map.of("a",0,"b",0),cycle);
  require(gaps.size()==2 && gaps.get(0).weakPrerequisiteIds().equals(List.of("b")));
  require(CPCompass.skillGraph(s,true,true).contains("↓"));
  require(CPCompass.gapAnalysis(Map.of()).contains("C exercise"));
  System.out.println("Checks passed");
 }
}
