import { createTheme } from "@mui/material/styles";
export const theme = createTheme({
 typography:{fontFamily:'"DM Sans", sans-serif',fontSize:14,button:{textTransform:"none",fontWeight:700},h1:{fontFamily:"Manrope, sans-serif"},h2:{fontFamily:"Manrope, sans-serif"},h3:{fontFamily:"Manrope, sans-serif"}},
 // Colour pairs are WCAG AA checked (PAR-3, ratios in .agent/tasks/PAR-3.md): contrastThreshold 4.5 makes
 // MUI pick label colours at AA, and action.disabled/disabledBackground replace MUI's 1.85:1 greys.
 palette:{contrastThreshold:4.5,primary:{main:"#720b73",contrastText:"#fff"},secondary:{main:"#20202b"},text:{primary:"#20202b",secondary:"#6b6977"},divider:"#e9e6ed",background:{default:"#f7f6f8",paper:"#fff"},success:{main:"#23744d"},warning:{main:"#8f560f"},error:{main:"#9e4f3b"},info:{main:"#0277bd"},action:{disabled:"#625f6c",disabledBackground:"#e9e6ed"}},
 shape:{borderRadius:9},
 components:{
  MuiButton:{defaultProps:{disableElevation:true},styleOverrides:{root:{borderRadius:9,textTransform:"none",fontSize:12,fontWeight:700,padding:"12px 18px"}}},
  MuiDialog:{styleOverrides:{paper:{border:"1px solid #e9e6ed",borderRadius:18,boxShadow:"0 14px 40px #173c2810"},root:{"& .MuiBackdrop-root":{backgroundColor:"rgba(21,38,29,.5)"}}}},
  MuiDialogTitle:{styleOverrides:{root:{fontFamily:"Manrope, sans-serif",fontWeight:700,fontSize:17}}},
  MuiOutlinedInput:{styleOverrides:{root:{borderRadius:9,backgroundColor:"#fff"},notchedOutline:{borderColor:"#e9e6ed"}}},
  MuiTab:{styleOverrides:{root:{textTransform:"none",fontWeight:700,fontSize:12}}},
  MuiTableCell:{styleOverrides:{root:{borderColor:"#e9e6ed"},head:{color:"#6b6977",fontWeight:700}}},
  MuiPaper:{styleOverrides:{root:{backgroundImage:"none"}}}
 }
});
